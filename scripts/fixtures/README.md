# Local demo configuration fixture

The screenshot task creates fresh Ed25519 host pins and P-256 software keys, encodes them in the
existing password-protected configuration format in memory, and imports that config into an empty
debug app profile. The private material never enters source control, CI artifacts, command-line
arguments, or the release APK. These synthetic profiles are for UI screenshots only and must never
be authorized on a real SSH server.
