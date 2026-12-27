# VxAddon: visually-confusable ASCII obfuscation names.

-dontshrink
-dontoptimize

-keepattributes *

-obfuscationdictionary obfuscation-dictionary.txt
-classobfuscationdictionary class-obfuscation-dictionary.txt

# Preserve Fabric/Meteor entrypoint.
-keep class com.vxaddon.addon.VxAddon {
    *;
}

# Preserve Mixin classes.
-keep class com.vxaddon.addon.mixin.** {
    *;
}

# Preserve enum classes and constants.
-keep enum com.vxaddon.addon.** {
    *;
}
