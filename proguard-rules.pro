# VxAddon: visually-confusable ASCII obfuscation names.
# Keep shrinking and optimization disabled for Fabric/Meteor compatibility.
-dontshrink
-dontoptimize
-dontpreverify

# Preserve metadata used by Fabric, Mixin and runtime annotations.
-keepattributes *

# Use l/I-only style names instead of a, b, c, d.
-obfuscationdictionary obfuscation-dictionary.txt
-classobfuscationdictionary class-obfuscation-dictionary.txt

# Preserve the Fabric/Meteor addon entrypoint.
-keep class com.vxaddon.addon.VxAddon {
    *;
}

# Preserve Mixin classes and their names referenced by vxaddon.mixins.json.
-keep class com.vxaddon.addon.mixin.** {
    *;
}

# Keep the two Fabric metadata resources in the archive.
-keepresourcefiles fabric.mod.json
-keepresourcefiles vxaddon.mixins.json
