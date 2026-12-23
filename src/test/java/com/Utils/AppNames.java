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

    // Page /sponsors
    public static final String PARTNERS = STAGING ? "Sponsors" : "Partners";
}
