package io.github.sumyabazar1.weather;

import android.content.Context;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.net.Uri;
import android.os.Bundle;

import java.util.Locale;

/** The language chosen in the launcher's settings; without the launcher, the last one known, and then the TV's own. */
final class Language {
    private Language() { }

    static Context wrap(Context base) {
        // A provider's context is there before its application's: no getApplicationContext() here.
        android.content.SharedPreferences kept = base.getSharedPreferences("language", Context.MODE_PRIVATE);
        String tag = kept.getString("tag", "");
        try {
            Bundle b = base.getContentResolver().call(Uri.parse("content://com.gathin.tvhome.timers"), "language", null, null);
            if (b != null && !tag.equals(b.getString("language", ""))) {
                tag = b.getString("language", "");
                kept.edit().putString("tag", tag).apply();
            }
        } catch (RuntimeException noLauncher) {
            // Not installed, or one from before this choice.
        }
        Locale tv = Resources.getSystem().getConfiguration().getLocales().get(0);
        Locale.setDefault(tag.isEmpty() ? tv : Locale.forLanguageTag(tag));
        if (tag.isEmpty()) return base;
        Configuration c = new Configuration(base.getResources().getConfiguration());
        c.setLocale(Locale.forLanguageTag(tag));
        return base.createConfigurationContext(c);
    }
}
