import { useEffect } from 'react';
import { legacyMarkup } from './legacyMarkup';

declare global { interface Window { __hifzLegacyBooted?: boolean; } }

/**
 * The complete existing Hifz Track interface is mounted intact during this
 * migration. Its original runtime is loaded as a classic script to preserve
 * global handlers and existing feature integrations while React conversion
 * proceeds screen-by-screen with parity tests.
 */
export function App() {
  useEffect(() => {
    if (window.__hifzLegacyBooted) return;
    window.__hifzLegacyBooted = true;
    const script = document.createElement('script');
    script.src = './legacy-app.js';
    script.async = false;
    script.onerror = () => {
      const status = document.getElementById('splashStatus');
      if (status) status.textContent = 'Application script could not be loaded.';
    };
    document.body.appendChild(script);
  }, []);
  return <div id="hifz-legacy-root" dangerouslySetInnerHTML={{ __html: legacyMarkup }} />;
}