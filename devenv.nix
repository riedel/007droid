{ config, inputs, lib, pkgs, ... }:

let
  # The devenv module's android-nixpkgs backend does not include system images.
  sdk = inputs.android-nixpkgs.sdk.${pkgs.stdenv.hostPlatform.system} (sdkPkgs: with sdkPkgs; [
    build-tools-35-0-0
    cmdline-tools-latest
    emulator
    platform-tools
    platforms-android-35
    system-images-android-35-default-x86-64
  ]);
in

{
  android = {
    enable = true;
    platforms.version = [ "35" ];
    buildTools.version = [ "35.0.0" ];
    ndk.enable = false;
  };

  languages.java.jdk.package = pkgs.jdk17;
  packages = [ pkgs.util-linux ];

  env = {
    ANDROID_HOME = lib.mkForce "${sdk}/share/android-sdk";
    GRADLE_USER_HOME = "${config.devenv.root}/.gradle-user-home";
  };

  enterShell = lib.mkMerge [
    # The module's base SDK setup hook exports its own path. Select the SDK
    # with the image before the module writes local.properties.
    (lib.mkBefore ''
      export ANDROID_HOME=${lib.escapeShellArg config.env.ANDROID_HOME}
      export ANDROID_SDK_ROOT="$ANDROID_HOME"
    '')
    (lib.mkAfter ''
      # The Android module writes an NDK path even when NDK is disabled.
      sed -i '/^ndk\.dir=/d' local.properties
      unset ANDROID_NDK_ROOT
      export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
    '')
  ];

  scripts.doctor.exec = builtins.readFile ./scripts/doctor.sh;
  scripts.avd-start.exec = builtins.readFile ./scripts/avd-start.sh;
}
