# keys/

`obu_cert.pem` is the **public** OBU certificate that App Garage `.epk` packages are encrypted to (`CN=tt18002`, issuer `IT5.YGOMI.COM CA`, RSA-1024, valid until 2032). The head unit decrypts with the matching private key in its firmware. That key isn't here and isn't needed to build.

It comes from [bugjosh/appgarage-dash](https://github.com/bugjosh/appgarage-dash) (MIT, [licence](../third_party/LICENSE-appgarage-dash.txt)), which extracted it from V37 InTouch firmware. Other community projects ship the identical file (SHA-256 fingerprint `98:FF:29:17:…:2F:D8:0B`).

An `.epk` built with it only installs on units whose firmware carries the matching key pair. If your unit uses a different one, replace this file with your own unit's public certificate.

Your **APK signing key** is a different thing: `build.ps1` keeps it in `%USERPROFILE%\.q50gauges\`, never in the repo.
