# Hifz Track — Native UI Experiment

This branch is a disposable architecture and interaction prototype.

## Stack
- React 18 + TypeScript
- Vite
- Capacitor 6 (Android target)

## Run
```bash
npm install
npm run dev
npm run build
```

To generate the Android platform locally:
```bash
npx cap add android
npm run cap:sync
npm run cap:open
```

## Important scope boundary
This is **not** the production Hifz Track app. It currently contains placeholder screens only. It does not include the existing Mushaf renderer, QCF fonts, student records, lesson system, reports, marking tools, audio integration, database, or persistent storage plugins. No existing production data is included or modified.

The experiment is intended to test the new application structure, touch feedback, screen transitions, responsive layout, and Capacitor packaging before any carefully planned feature migration.
