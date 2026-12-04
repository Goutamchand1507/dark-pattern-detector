package com.darkpattern.report;

import com.darkpattern.model.Category;
import com.darkpattern.model.Finding;
import com.darkpattern.model.PageObservation;
import com.darkpattern.model.ScanResult;
import com.darkpattern.model.Severity;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Writes one self-contained HTML report (screenshots are embedded, no other files needed). */
public final class HtmlReportWriter {

    private HtmlReportWriter() { }

    public static Path write(ScanResult r, Path dir) throws IOException {
        Files.createDirectories(dir);
        String name = "dark-pattern-report-"
                + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + ".html";
        Path file = dir.resolve(name);
        Files.writeString(file, build(r), StandardCharsets.UTF_8);
        return file;
    }

    static String build(ScanResult r) {
        StringBuilder h = new StringBuilder(16_000);
        String color = r.score() >= 85 ? "#2e7d32" : r.score() >= 60 ? "#f9a825" : r.score() >= 35 ? "#ef6c00" : "#c62828";

        h.append("<!DOCTYPE html><html lang='en'><head><meta charset='utf-8'>")
                .append("<meta name='viewport' content='width=device-width, initial-scale=1'>")
                .append("<title>Dark Pattern Report</title><style>")
                .append("body{font-family:Segoe UI,Arial,sans-serif;background:#f3f4f7;margin:0;color:#222}")
                .append(".top{background:#1f2937;color:#fff;padding:24px 32px}")
                .append(".top h1{margin:0 0 4px;font-size:24px}.top p{margin:0;color:#cbd5e1;font-size:14px}")
                .append(".wrap{max-width:1000px;margin:24px auto;padding:0 16px}")
                .append(".card{background:#fff;border-radius:10px;padding:20px 24px;margin-bottom:20px;box-shadow:0 1px 3px rgba(0,0,0,.08)}")
                .append(".score{display:flex;align-items:center;gap:28px;flex-wrap:wrap}")
                .append(".ring{width:130px;height:130px;border-radius:50%;border:12px solid ").append(color)
                .append(";display:flex;flex-direction:column;align-items:center;justify-content:center}")
                .append(".ring b{font-size:38px;color:").append(color).append("}.ring span{font-size:12px;color:#666}")
                .append(".grade{font-size:22px;font-weight:700;color:").append(color).append("}")
                .append(".pill{display:inline-block;padding:2px 10px;border-radius:12px;font-size:12px;font-weight:700;color:#fff}")
                .append(".HIGH{background:#c62828}.MEDIUM{background:#ef6c00}.LOW{background:#f9a825;color:#222}")
                .append("table{width:100%;border-collapse:collapse}td,th{padding:9px 8px;border-bottom:1px solid #eee;text-align:left;font-size:14px;vertical-align:top}")
                .append(".ok{color:#2e7d32;font-weight:700}.bad{color:#c62828;font-weight:700}")
                .append(".finding{border-left:5px solid #ccc;background:#fafafa;padding:10px 14px;margin:10px 0;border-radius:4px}")
                .append(".finding.HIGH{border-color:#c62828}.finding.MEDIUM{border-color:#ef6c00}.finding.LOW{border-color:#f9a825}")
                .append(".ev{color:#555;font-size:13px;margin-top:4px;word-break:break-word}")
                .append("img{max-width:100%;border:1px solid #ddd;border-radius:6px;margin-top:10px}")
                .append("h2{margin:0 0 12px;font-size:19px}h3{margin:0 0 4px;font-size:16px}.url{color:#666;font-size:13px;word-break:break-all}")
                .append("summary{cursor:pointer;color:#1565c0;font-size:14px;margin-top:8px}")
                .append(".note{font-size:13px;color:#555}")
                .append("</style></head><body>");

        h.append("<div class='top'><h1>Pop-up and Dark Pattern Detector</h1><p>Report generated ")
                .append(esc(r.generatedAt())).append(" &middot; ").append(r.pages().size()).append(" page(s) scanned</p></div>");
        h.append("<div class='wrap'>");

        // Score card
        h.append("<div class='card score'><div class='ring'><b>").append(r.score()).append("</b><span>out of 100</span></div>")
                .append("<div><div class='grade'>").append(esc(r.grade())).append("</div>")
                .append("<p>Trust score is based on the number and seriousness of the dark patterns found.</p>")
                .append("<span class='pill HIGH'>High: ").append(r.count(Severity.HIGH)).append("</span> ")
                .append("<span class='pill MEDIUM'>Medium: ").append(r.count(Severity.MEDIUM)).append("</span> ")
                .append("<span class='pill LOW'>Low: ").append(r.count(Severity.LOW)).append("</span></div></div>");

        // Category table
        h.append("<div class='card'><h2>What was checked</h2><table><tr><th>Check</th><th>What it means</th><th>Result</th></tr>");
        for (Category c : Category.values()) {
            long n = r.findings().stream().filter(f -> f.category() == c).count();
            h.append("<tr><td><b>").append(esc(c.title())).append("</b></td><td>").append(esc(c.whatItIs()))
                    .append(" <span class='note'>").append(esc(c.whyItMatters())).append("</span></td><td>")
                    .append(n == 0 ? "<span class='ok'>&#10004; Nothing found</span>"
                            : "<span class='bad'>&#9888; " + n + " issue" + (n > 1 ? "s" : "") + "</span>")
                    .append("</td></tr>");
        }
        h.append("</table></div>");

        // Pages and findings
        for (PageObservation p : r.pages()) {
            h.append("<div class='card'><h3>Step ").append(p.step()).append(": ").append(esc(p.title())).append("</h3>")
                    .append("<div class='url'>").append(esc(p.url())).append("</div>");
            boolean any = false;
            for (Finding f : r.findings()) {
                if (f.step() != p.step()) continue;
                any = true;
                h.append("<div class='finding ").append(f.severity().name()).append("'>")
                        .append("<span class='pill ").append(f.severity().name()).append("'>")
                        .append(esc(f.severity().label())).append("</span> <b>").append(esc(f.category().title()))
                        .append("</b><div>").append(esc(f.message())).append("</div>");
                if (f.evidence() != null && !f.evidence().isBlank()) {
                    h.append("<div class='ev'>").append(esc(f.evidence())).append("</div>");
                }
                h.append("</div>");
            }
            if (!any) {
                h.append("<p class='ok'>&#10004; No dark patterns detected on this page.</p>");
            }
            if (p.screenshotBase64() != null) {
                h.append("<details><summary>Show screenshot of this page</summary><img alt='Screenshot' src='data:image/png;base64,")
                        .append(p.screenshotBase64()).append("'></details>");
            }
            h.append("</div>");
        }

        h.append("<div class='card note'><b>How to read this report.</b> The tool uses automatic checks (heuristics). ")
                .append("A finding is a strong hint that deserves a manual look, not legal proof. ")
                .append("Some real shops may show a static \"in stock\" number honestly, which is why those are marked Medium and not High.")
                .append("</div></div></body></html>");
        return h.toString();
    }

    private static String esc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }
}
