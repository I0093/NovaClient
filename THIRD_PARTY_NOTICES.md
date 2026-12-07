# THIRD_PARTY_NOTICES — Nova Client

This file lists the third-party components included in Nova Client and their
licenses. The full license texts are in the app's Licenses screen.

## Aether core (MASQUE)
- Source: https://github.com/patterniha/Aether
- Version used: commit d58f9d568083129ce2c767c85054021eb3ee6a38
  (the commit pinned by PattNG tag 2.4.3-P77, 24 October 2026 — the version
  Nova Client is based on; see note below)
- Author: CluvexStudio
- License: GNU Affero General Public License v3.0 (AGPL-3.0)
- The Aether core is included as a native library (libaether.so) in the app.
  Under the AGPL, the corresponding source of this exact version must remain
  available. The upstream repository above provides it at the stated commit.

Note on exactness: Nova Client's own repository declares the Aether
submodule in .gitmodules but does not yet pin a commit in its main tree.
The commit above is the one PattNG 2.4.3-P77 pins and is the version the
built library is identified with. Pinning the same commit in Nova Client's
own repository is a remaining step before publication.

## Xray core
- Source: https://github.com/XTLS/Xray-core
- License: Mozilla Public License 2.0 (MPL-2.0)
- Included as the V2Ray/Xray native core (libv2ray.aar / libgojni).

## PattNG (base of this fork)
- Source: https://github.com/patterniha/PattNG (tag 2.4.3-P77)
- License: GNU General Public License v3.0 (GPL-3.0)
- Nova Client is a fork of PattNG. The GPL-3.0 license text is included
  in the repository (LICENSE) and the Licenses screen.

## v2rayNG (upstream of PattNG)
- Source: https://github.com/2dust/v2rayNG
- License: GNU General Public License v3.0 (GPL-3.0)
