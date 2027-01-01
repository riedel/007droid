{ config, inputs, lib, pkgs, ... }:

let
  adbSdk = inputs.android-nixpkgs.sdk.${pkgs.stdenv.hostPlatform.system} (sdkPkgs:
    with sdkPkgs; [ platform-tools ]);
  waydroidWorkflow = pkgs.writeShellApplication {
    name = "android-waydroid";
    runtimeInputs = [
      adbSdk
      pkgs.waydroid
      pkgs.coreutils
      pkgs.gawk
      pkgs.gnugrep
      pkgs.iproute2
    ];
    text = builtins.readFile ./.agents/skills/android-dev-kit/scripts/waydroid.sh;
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
    runtimeInputs = [ pkgs.coreutils waydroidWorkflow hotSwanCli ];
    text = builtins.readFile ./scripts/hotswan-waydroid.sh;
  };
  sshLab = pkgs.writeShellApplication {
    name = "007droid-ssh-lab";
    runtimeInputs = [ pkgs.openssh pkgs.iproute2 pkgs.util-linux pkgs.gawk pkgs.gnugrep pkgs.coreutils ];
    text = builtins.readFile ./scripts/ssh-lab.sh;
  };
in

{
  imports = [ ./.agents/skills/android-dev-kit/devenv.nix ];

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

}
