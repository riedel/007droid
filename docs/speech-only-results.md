# Demo — exploratory speech evidence only

The earlier launch attempt was invalid: I heard TalkBack settings and could not confirm app entry.

The operator supplied the new entry speech: “SSH keys”, “007droid”, “Use light theme. Button. Out of list”. I did not launch the app. Below are excerpts in order. Silent means `(no fresh speech captured)`.

- `tab tab tab tab`: “Work Git. git@github.com. Button”, “Lab server. till@lab.example.org. Button”, “Home NAS. till@nas.home. Button”, “New sample request. Button”.
- `enter listen tab tab`: “Review request 1 for git at github.com. SSH sign-in”, “Use light theme. Button”, “Approve once. Button”, “Deny. Button”. The next `tab` included “Use light theme. Button”, “SSH keys”, “Request expired. Recent activity · Work Git”.
- From “New sample request. Button”, `enter tab tab`: “Review request 2 for git at github.com. SSH sign-in”, “Approve once. Button”, “Deny. Button”. `enter listen`: “SSH keys”, “Request denied. Recent activity · Work Git”, “Use light theme. Button”, “Double-tap to activate”.
- `down down down down down` traversed the same three account buttons and sample button, then silence. `up down` returned via “Home NAS. till@nas.home. Button” to “New sample request. Button”.
- `enter down down down`: “Review request 3 for git at github.com. SSH sign-in”, “Approve once. Button”, “Deny. Button”, silence. `up` included “Approve once. Button”, “Double-tap to activate”, “SSH keys”, “Request expired. Recent activity · Work Git”. `down` announced Work Git.
- `right right left reverse reverse`: “Use light theme. Button”, silence, “Work Git. git@github.com. Button”, “Use light theme. Button”, “New sample request. Button”.
- `enter reverse`: “Review request 4 for git at github.com. SSH sign-in”, “Deny. Button”, “Double-tap to activate”. `enter listen`: “SSH keys”, “Request denied. Recent activity · Work Git”, “Use light theme. Button”, “Double-tap to activate”.

I heard account, destination, operation and request number. I heard no verification status, originating machine, or time remaining on these paths. I heard outcomes but did not reach a history control. I did not activate account buttons, approve requests or change settings. These observations precede the goal-based session.
