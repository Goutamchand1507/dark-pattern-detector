package com.darkpattern.model;

/** The kinds of dark patterns this tool looks for. */
public enum Category {
    COUNTDOWN("Fake countdown timer",
            "A timer that creates panic but is not a real deadline.",
            "Countdowns that restart on reload, or never move, push people to buy fast without thinking."),
    SCARCITY("Fake scarcity and social pressure",
            "Messages like \"Only 2 left\" or \"37 people are viewing this\".",
            "If the numbers never change or jump randomly, they are marketing text and not live data."),
    PRESELECTED("Pre-ticked add-ons",
            "Paid extras or consents that are already ticked for you.",
            "People pay for insurance, donations or subscriptions they never chose."),
    HIDDEN_FEES("Hidden fees (drip pricing)",
            "Extra charges that appear only in later steps of checkout.",
            "The price you saw first is not the price you pay."),
    CONFIRMSHAMING("Confirmshaming",
            "Decline buttons written to make you feel guilty.",
            "Wording like \"No thanks, I don't like saving money\" manipulates emotions."),
    POPUP("Intrusive pop-ups",
            "Pop-ups that block the page, or have a tiny or missing close button.",
            "They trap users into acting (subscribing, accepting) just to continue.");

    private final String title;
    private final String whatItIs;
    private final String whyItMatters;

    Category(String title, String whatItIs, String whyItMatters) {
        this.title = title;
        this.whatItIs = whatItIs;
        this.whyItMatters = whyItMatters;
    }

    public String title() { return title; }
    public String whatItIs() { return whatItIs; }
    public String whyItMatters() { return whyItMatters; }
}
