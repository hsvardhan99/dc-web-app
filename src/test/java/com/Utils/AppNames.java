package com.Utils;

/*
 * Staging and production are set up a little differently. The url in
 * config.properties decides which one the tests expect, so changing the url
 * is enough. If a name changes in the app, change it only here.
 */
public class AppNames {

    public static final boolean STAGING = ConfigReader.getProperty("url").contains("staging");

    // Page /directory/exhibitors
    public static final String EXHIBITORS = STAGING ? "Partners" : "Exhibitors";

    // The row at the top of /directory/exhibitors
    public static final String FEATURED_EXHIBITORS = STAGING ? "Featured Partner" : "Featured Exhibitors";

    // Page /sponsors
    public static final String PARTNERS = STAGING ? "Sponsors" : "Partners";

    // Title of the page of one exhibitor, and of one partner
    public static final String EXHIBITOR_DETAILS = STAGING ? "Partner Details" : "Exhibitor Details";
    public static final String PARTNER_DETAILS = STAGING ? "Sponsor Details" : "Partner Details";

    // Staging's Sessions page has only the tabs All Sessions and AI Recommended
    public static final boolean SESSIONS_HAVE_MY_TABS = !STAGING;
}
