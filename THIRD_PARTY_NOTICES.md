# Third-party notices

## Phosphor Icons

The icons in `app/src/main/res/drawable/ic_*.xml` (other than the launcher icon) are converted from
[Phosphor Icons](https://phosphoricons.com), Copyright (c) 2023 Phosphor Icons, MIT License. The
license text is in `LICENSES/MIT.txt`.

## Plus Jakarta Sans

The app's typeface comes with the PvotLib design system:
[Plus Jakarta Sans](https://github.com/tokotype/PlusJakartaSans), Copyright 2020 The Plus Jakarta
Sans Project Authors, SIL Open Font License 1.1. The license text is in
`PvotLib/LICENSES/OFL-1.1.txt`.

## Prior art

PvotEqualizer's audio design was studied against two GPL-3.0 projects, with thanks:

- [OpenEQ](https://github.com/Turbofan3360/OpenEQ) — the session-broadcast approach for attaching an
  effect to other apps' audio.
- [Equalizer314](https://github.com/bearinmindcat/Equalizer314) — the `DynamicsProcessing` band
  model, its per-session handling and the limits of the public pre-EQ API.

No code from either project is included yet. `core/dsp/` is an
independent implementation. If code is ever ported from one of them, its copyright and license
header stays in the file and the credit moves here.
