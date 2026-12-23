import { useState } from 'react';

type Tab = 'home' | 'reader' | 'students' | 'reports';

const tabs: { id: Tab; label: string; glyph: string }[] = [
  { id: 'home', label: 'Home', glyph: '⌂' },
  { id: 'reader', label: 'Mushaf', glyph: '۞' },
  { id: 'students', label: 'Students', glyph: '♙' },
  { id: 'reports', label: 'Progress', glyph: '▥' },
];

export function App() {
  const [active, setActive] = useState<Tab>('home');
  const [showActions, setShowActions] = useState(false);

  return (
    <main className="app-shell">
      <header className="topbar">
        <div className="brand-mark">ح</div>
        <div className="brand-copy"><strong>Hifz Track</strong><span>Native experience lab</span></div>
        <button className="avatar" aria-label="Profile">R</button>
      </header>

      <section className="content" key={active}>
        {active === 'home' && <>
          <p className="eyebrow">YOUR LEARNING SPACE</p>
          <h1>Assalamu Alaikum</h1>
          <p className="muted">A calmer, smoother way to manage your Hifz journey.</p>
          <article className="hero-card">
            <div><span className="eyebrow light">TODAY'S FOCUS</span><h2>Make steady progress</h2><p>Keep your daily lesson and revision in view.</p></div>
            <div className="hero-symbol">۞</div>
          </article>
          <div className="section-heading"><h2>Overview</h2><span>Sample preview</span></div>
          <div className="metric-grid">
            <article className="metric"><span>Lessons</span><strong>—</strong><small>Connect existing data later</small></article>
            <article className="metric"><span>Revision</span><strong>—</strong><small>Existing records preserved</small></article>
          </div>
          <article className="note-card"><span className="note-icon">✦</span><div><strong>UI prototype only</strong><p>This branch tests layout, transitions and touch response. It does not contain live Hifz Track data or features.</p></div></article>
        </>}

        {active === 'reader' && <><p className="eyebrow">READING SPACE</p><h1>Mushaf</h1><article className="placeholder"><span>۞</span><strong>Reader integration comes later</strong><p>The current Mushaf renderer and page dimensions are not included in this UI experiment yet.</p></article></>}
        {active === 'students' && <><p className="eyebrow">MANAGEMENT</p><h1>Students</h1><article className="placeholder"><span>♙</span><strong>Student profiles</strong><p>Prototype screen. No student records have been copied or changed.</p></article></>}
        {active === 'reports' && <><p className="eyebrow">INSIGHTS</p><h1>Progress</h1><article className="placeholder"><span>▥</span><strong>Progress dashboard</strong><p>Prototype screen. No report calculations or lesson history are connected.</p></article></>}
      </section>

      <button className="quick-action" onClick={() => setShowActions(v => !v)} aria-expanded={showActions} aria-label="Quick actions">{showActions ? '×' : '+'}</button>
      {showActions && <div className="action-popover"><button onClick={() => setActive('reader')}>Open Mushaf</button><button onClick={() => setActive('students')}>View students</button><button onClick={() => setActive('reports')}>View progress</button></div>}

      <nav className="bottom-nav" aria-label="Main navigation">
        {tabs.map(tab => <button key={tab.id} className={active === tab.id ? 'nav-item active' : 'nav-item'} onClick={() => { setActive(tab.id); setShowActions(false); }}><span>{tab.glyph}</span><small>{tab.label}</small></button>)}
      </nav>
    </main>
  );
}