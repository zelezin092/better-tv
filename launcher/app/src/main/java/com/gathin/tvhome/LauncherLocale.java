package com.gathin.tvhome;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * locale: the language the launcher shows itself in, instead of the TV's. A China-market Xiaomi offers Chinese and
 * English only, so a Vietnamese owner saw the launcher in Chinese although it is translated into Vietnamese.
 * Each activity wraps its base context here; an empty or malformed tag leaves the TV's language.
 */
final class LauncherLocale {
    // Subtags after the language, so "sr-Latn" and "ar-EG-u-nu-latn" (Arabic with Western digits) pass too.
    private static final Pattern TAG = Pattern.compile("[a-z]{2,3}(-[A-Za-z0-9]{1,8})*");

    /** Local change: the languages offered on the TV: the ones all three apps are translated into. "" is the TV's own. */
    static final String[] OFFERED = {"", "en", "pt-BR", "es", "ar", "zh-CN", "ko", "ja", "fr", "de", "it", "ru", "tr"};

    private LauncherLocale() {
    }

    /** A language in its own words, "Português" or "日本語", so that its reader finds it whatever is on screen now. */
    static String name(String tag) {
        Locale l = Locale.forLanguageTag(tag);
        if (l.getLanguage().equals("zh")) return "简体中文";
        String s = l.getDisplayLanguage(l);
        return s.isEmpty() ? tag : s.substring(0, 1).toUpperCase(l) + s.substring(1);
    }

    /** The Locale for a config tag such as "vi", "pt-BR" or "ar-EG-u-nu-latn", or null for "" or anything that is not a plain tag. */
    static Locale parse(String tag) {
        if (tag == null || !TAG.matcher(tag.trim()).matches()) return null;
        return Locale.forLanguageTag(tag.trim());
    }

    /** base with the configured language, or base itself when locale is off. */
    static Context wrap(Context base) {
        Locale locale = parse(Config.load(base).locale);
        if (locale == null) {
            // Back to the TV's language after another one was in use.
            Locale.setDefault(Resources.getSystem().getConfiguration().getLocales().get(0));
            return base;
        }
        // Formatters that take no Context (the clock's date, the lunar line) follow the default locale.
        Locale.setDefault(locale);
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.setLocale(locale);
        return base.createConfigurationContext(c);
    }
}
