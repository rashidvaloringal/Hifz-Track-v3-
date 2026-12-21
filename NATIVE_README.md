# Hifz Track Native — project planning branch

This branch starts the Native Android re-engineering plan. The current web/Capacitor source remains intact while the new implementation is designed and built.

Read in this order:
1. NATIVE_TECHNICAL_BLUEPRINT.md
2. SOURCE_TO_NATIVE_MAPPING.md
3. FEATURE_PARITY_MATRIX.md

No Native app implementation is claimed by these documents. The parity matrix starts at NOT STARTED. The first implementation milestone is a complete source/data audit, followed by a minimal native shell that matches the old UI, then feature-by-feature migration.

Primary device: MODIO M19, Android 7.0 / API 24, MediaTek MT6735. Exact RAM, display resolution, density and ABI still need measurement on the physical device.
