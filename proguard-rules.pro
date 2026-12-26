# Conservative VxAddon obfuscation rules.
# Keep Fabric/Meteor entrypoint and all Mixin classes at their declared names.
# Do not shrink or optimize: this reduces compatibility risk with Fabric/Meteor.

-dontshrink
-dontoptimize
-dontpreverify

-keepattributes *
-renamesourcefileattribute SourceFile

-keep class com.vxaddon.addon.VxAddon {
    *;
}

-keep class com.vxaddon.addon.mixin.** {
    *;
}
-ignorewarnings
