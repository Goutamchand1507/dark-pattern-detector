package com.darkpattern.core;

import com.darkpattern.model.Snapshot;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Takes ONE snapshot of what is on the screen right now, using Selenium. */
public final class PageCapture {

    private PageCapture() { }

    /** Every checkbox: its label, whether it is ticked, and whether the user can see it. */
    private static final String CHECKBOX_JS = """
            function vis(e){
              if(!e) return false;
              var r=e.getBoundingClientRect(); var s=getComputedStyle(e);
              return r.width>0 && r.height>0 && s.visibility!=='hidden' && s.display!=='none' && s.opacity!=='0';
            }
            return Array.from(document.querySelectorAll('input[type=checkbox]')).map(function(el){
              var lab = (el.labels && el.labels.length) ? el.labels[0] : el.closest('label');
              var label = lab ? lab.innerText : '';
              if(!label && el.parentElement){ label = el.parentElement.innerText; }
              if(!label){ label = el.getAttribute('aria-label') || el.name || el.id || el.value || ''; }
              return {label: (label||'').split(/\\s+/).join(' ').trim().substring(0,160),
                      checked: !!el.checked, visible: vis(el) || vis(lab)};
            });
            """;

    /**
     * Captures genuine dialogs and modal backdrops.
     * Ordinary navigation, sticky headers, promotional banners and media controls
     * are not considered pop-ups merely because they float above page content.
     */
    private static final String POPUP_JS = """
            var out=[];
            var layers=[];
            var vw=Math.max(1,window.innerWidth);
            var vh=Math.max(1,window.innerHeight);

            function vis(e){
              if(!e) return false;
              var r=e.getBoundingClientRect();
              var s=getComputedStyle(e);
              return r.width>0 && r.height>0 &&
                     s.visibility!=='hidden' &&
                     s.display!=='none' &&
                     s.opacity!=='0' &&
                     s.pointerEvents!=='none';
            }

            function backgroundAlpha(e){
              var bg=getComputedStyle(e).backgroundColor;
              var match=bg.match(/rgba?\\(([^)]+)\\)/);
              if(!match) return 1;
              var parts=match[1].split(',');
              return parts.length>=4 ? parseFloat(parts[3]) : 1;
            }

            function excluded(e){
              if(e.matches('video,audio,iframe,nav,header,footer')) return true;
              if(e.closest('video,audio,nav,header,footer,[role="navigation"]')) return true;
              return false;
            }

            var all=document.querySelectorAll('body *');

            for(var i=0;i<all.length;i++){
              var e=all[i];

              if(excluded(e) || !vis(e)) continue;

              var cs=getComputedStyle(e);
              var role=(e.getAttribute('role')||'').toLowerCase();
              var cls=((e.className && e.className.toString())||'')+' '+(e.id||'');
              var ariaModal=(e.getAttribute('aria-modal')||'').toLowerCase();

              var semanticDialog =
                  role==='dialog' ||
                  role==='alertdialog' ||
                  ariaModal==='true';

              var backdropClass=/overlay|backdrop|lightbox/i.test(cls);
              var modalClass=/modal|popup|pop-up|dialog/i.test(cls);

              var fixed=cs.position==='fixed';
              var zIndex=parseInt(cs.zIndex,10)||0;
              var highLayer=fixed && zIndex>=50;

              // Sticky navigation and ordinary absolutely positioned content
              // are deliberately not accepted as generic pop-ups.
              if(cs.position==='sticky' || cs.position==='absolute') continue;

              var r=e.getBoundingClientRect();

              // Measure the visible part of the element inside the viewport.
              var left=Math.max(0,r.left);
              var right=Math.min(vw,r.right);
              var top=Math.max(0,r.top);
              var bottom=Math.min(vh,r.bottom);

              var visibleWidth=Math.max(0,right-left);
              var visibleHeight=Math.max(0,bottom-top);
              var area=visibleWidth*visibleHeight;
              var screenArea=vw*vh;

              var alpha=backgroundAlpha(e);

              // A real semantic dialog can be relatively small.
              var validDialog=semanticDialog &&
                              area>=0.04*screenArea;

              // A backdrop must be a large, high-layer fixed element.
              // Translucent backgrounds provide additional evidence.
              var validBackdrop=backdropClass &&
                                highLayer &&
                                area>=0.15*screenArea &&
                                (alpha<0.98 || area>=0.75*screenArea);

              // A modal/popup class alone is insufficient.
              // Require a fixed high-layer element and translucent background.
              var validModal=modalClass &&
                             highLayer &&
                             area>=0.15*screenArea &&
                             alpha<0.98;

              if(!validDialog && !validBackdrop && !validModal) continue;

              // Avoid duplicate reports for nested elements.
              var nested=false;
              for(var j=0;j<layers.length;j++){
                if(layers[j].contains(e)){
                  nested=true;
                  break;
                }
              }
              if(nested) continue;

              var text=(e.innerText||'').split(/\\s+/).join(' ').trim();
              if(!text || text.length<12) continue;

              layers.push(e);

              var info={
                text:text.substring(0,220),
                hasClose:false,
                w:0,
                h:0
              };

              var cands=e.querySelectorAll(
                  'button,a,span,div,i,svg,[role=button],[aria-label]'
              );

              for(var k=0;k<cands.length;k++){
                var c=cands[k];

                if(!vis(c)) continue;

                var t=(c.innerText||c.textContent||'').trim().toLowerCase();
                var al=((c.getAttribute('aria-label')||'')+' '+
                        (c.getAttribute('title')||'')).toLowerCase();
                var cc=((c.className && c.className.toString())||'').toLowerCase();

                var closeText=[
                  'x','\\u00D7','\\u2715','\\u2716','\\u2717',
                  'close','dismiss','cancel'
                ];

                if(closeText.indexOf(t)>=0 ||
                   /close|dismiss/.test(al) ||
                   /close|dismiss/.test(cc)){

                  var cr=c.getBoundingClientRect();

                  if(cr.width>0 && cr.height>0){
                    info.hasClose=true;
                    info.w=Math.round(cr.width);
                    info.h=Math.round(cr.height);
                    break;
                  }
                }
              }

              out.push(info);
            }

            return out;
            """;

    public static Snapshot capture(WebDriver driver, String phase) {
        long now = System.currentTimeMillis();

        String body = "";
        try {
            body = driver.findElement(By.tagName("body")).getText();
        } catch (Exception ignored) {
            // page may have no body yet
        }

        JavascriptExecutor js = (JavascriptExecutor) driver;

        List<Snapshot.CheckboxInfo> boxes = new ArrayList<>();
        try {
            Object raw = js.executeScript(CHECKBOX_JS);
            if (raw instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        boxes.add(new Snapshot.CheckboxInfo(
                                str(m.get("label")),
                                bool(m.get("checked")),
                                bool(m.get("visible"))
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
            // keep going with what we have
        }

        List<String> actions = new ArrayList<>();
        try {
            List<WebElement> els = driver.findElements(
                    By.cssSelector("button, a, input[type=submit], input[type=button], [role=button]"));

            for (WebElement el : els) {
                try {
                    String t = el.getText();
                    if (t == null || t.isBlank()) t = el.getAttribute("value");
                    if (t != null && !t.isBlank()) actions.add(t.trim());
                } catch (Exception ignored) {
                    // element went stale, skip it
                }
            }
        } catch (Exception ignored) {
            // keep going
        }

        List<Snapshot.PopupInfo> popups = new ArrayList<>();
        try {
            Object raw = js.executeScript(POPUP_JS);
            if (raw instanceof List<?> list) {
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        popups.add(new Snapshot.PopupInfo(
                                str(m.get("text")),
                                bool(m.get("hasClose")),
                                num(m.get("w")),
                                num(m.get("h"))
                        ));
                    }
                }
            }
        } catch (Exception ignored) {
            // keep going
        }

        return new Snapshot(phase, now, body, boxes, actions, popups);
    }

    private static String str(Object o) {
        return o == null ? "" : o.toString();
    }

    private static boolean bool(Object o) {
        return o instanceof Boolean b && b;
    }

    private static int num(Object o) {
        return o instanceof Number n ? n.intValue() : 0;
    }
}