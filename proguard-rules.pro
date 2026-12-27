
# VxAddon: visually-confusable ASCII obfuscation names.

# Disable shrinking and optimization.
-dontshrink
-dontoptimize

# IMPORTANT:
# Do NOT use -dontpreverify.
# Let ProGuard generate valid StackMapFrame information.

# Preserve metadata.
-keepattributes *

# Obfuscation dictionaries.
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
