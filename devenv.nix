{ config, inputs, lib, pkgs, ... }:

let
  sdk = inputs.android-nixpkgs.sdk.${pkgs.stdenv.hostPlatform.system} (sdkPkgs:
    with sdkPkgs; [
      build-tools-36-0-0
      cmdline-tools-latest
      platform-tools
      platforms-android-36
    ] ++ lib.optionals config.android.emulator.enable [
      emulator
      system-images-android-35-default-x86-64
    ]);
  waydroidWorkflow = pkgs.writeShellApplication {
    name = "007droid-waydroid";
    runtimeInputs = [ sdk pkgs.waydroid pkgs.coreutils pkgs.gawk pkgs.gnugrep pkgs.iproute2 ];
    text = builtins.readFile ./scripts/waydroid.sh;
  };
  versions = (builtins.fromTOML (builtins.readFile ./gradle/libs.versions.toml)).versions;
  hotSwanJar = pkgs.fetchurl {
    url = "https://repo.maven.apache.org/maven2/com/github/skydoves/compose/hotswan/hotswan-cli/${versions.hotswan}/hotswan-cli-${versions.hotswan}-all.jar";
    hash = "sha256-uNGSPPMX55mAZJvoTVqbQGD9pvRPUxUHG+x9LSkxolM=";
  };
  hotSwanCli = pkgs.writeShellScriptBin "hotswan" ''
    exec ${config.languages.java.jdk.package}/bin/java -jar ${hotSwanJar} "$@"
  '';
  hotSwanWorkflow = pkgs.writeShellApplication {
    name = "hotswan-waydroid";
    runtimeInputs = [ sdk pkgs.coreutils waydroidWorkflow hotSwanCli ];
    text = builtins.readFile ./scripts/hotswan-waydroid.sh;
  };
  sshLab = pkgs.writeShellApplication {
    name = "007droid-ssh-lab";
    runtimeInputs = [ pkgs.openssh pkgs.iproute2 pkgs.util-linux pkgs.gawk pkgs.gnugrep pkgs.coreutils ];
    text = builtins.readFile ./scripts/ssh-lab.sh;
  };
in

{
  android = {
    enable = true;
    platforms.version = [ "36" ];
    buildTools.version = [ "36.0.0" ];
    emulator.enable = lib.mkDefault false;
    systemImages.enable = false;
    ndk.enable = false;
  };

  languages.java.jdk.package = pkgs.jdk17;

  env = {
    ANDROID_HOME = lib.mkForce "${sdk}/share/android-sdk";
    GRADLE_USER_HOME = "${config.devenv.root}/.gradle-user-home";
  };

  enterShell = lib.mkMerge [
    # Select the pinned SDK before the module writes local.properties.
    (lib.mkBefore ''
      export ANDROID_HOME=${lib.escapeShellArg config.env.ANDROID_HOME}
      export ANDROID_SDK_ROOT="$ANDROID_HOME"
    '')
    (lib.mkAfter ''
      # The Android module writes an NDK path even when NDK is disabled.
      sed -i '/^ndk\.dir=/d' local.properties
      unset ANDROID_NDK_ROOT
      export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/build-tools/36.0.0:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
    '')
  ];

  scripts.doctor.exec = builtins.readFile ./scripts/doctor.sh;
  scripts.build-debug.exec = ''
    cd "$DEVENV_ROOT" || exit
    exec ./gradlew :app:assembleDebug "$@"
  '';

  profiles.avd.module = {
    android.emulator.enable = true;
    packages = [ pkgs.util-linux ];
    enterShell = lib.mkAfter ''
      export PATH="$ANDROID_HOME/emulator:$PATH"
    '';
    scripts.avd-start.exec = builtins.readFile ./scripts/avd-start.sh;
  };

  profiles.hotswan.module.packages = [ hotSwanWorkflow ];

  profiles.lab.module.scripts = {
    lab-up.exec = "exec ${lib.getExe sshLab} up";
    lab-test.exec = "exec ${lib.getExe sshLab} test";
    lab-down.exec = "exec ${lib.getExe sshLab} down";
  };

  git-hooks.hooks.spotless-ktlint = {
    enable = true;
    name = "Spotless (ktlint)";
    entry = "./gradlew spotlessCheck --daemon";
    types = [ "kotlin" ];
    pass_filenames = false;
  };

  profiles.waydroid.module = {
    packages = [ pkgs.waydroid pkgs.weston ];
    env.WAYLAND_DISPLAY = "waydroid-${builtins.substring 0 12 (builtins.hashString "sha256" config.devenv.root)}";

    scripts.waydroid-check.exec = "exec ${lib.getExe waydroidWorkflow} check";
    scripts.waydroid-deploy.exec = "exec ${lib.getExe waydroidWorkflow} deploy";
    scripts.waydroid-shot.exec = "exec ${lib.getExe waydroidWorkflow} shot";

    scripts.waydroid-display.exec = ''
      set -eu
      if [[ -z "''${XDG_RUNTIME_DIR:-}" || ! -d "$XDG_RUNTIME_DIR" || ! -O "$XDG_RUNTIME_DIR" ]]; then
        printf 'Waydroid needs a user-owned XDG_RUNTIME_DIR for its Wayland socket.\n' >&2
        exit 1
      fi
      exec weston --backend=headless --renderer=pixman --socket="$WAYLAND_DISPLAY" --idle-time=0
    '';
  };
}
