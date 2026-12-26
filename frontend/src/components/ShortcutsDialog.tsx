import { Modal } from './Modal'

const SHORTCUTS: [string[], string][] = [
  [['/'], 'Search clients'],
  [['n'], 'Add a new client'],
  [['g', 'd'], 'Go to the dashboard'],
  [['g', 'c'], 'Go to clients'],
  [['g', 's'], 'Go to cases'],
  [['t'], 'Switch light / dark theme'],
  [['Esc'], 'Close a dialog or panel'],
  [['?'], 'Show this list'],
]

export function ShortcutsDialog({ onClose }: { onClose: () => void }) {
  return (
    <Modal title="Keyboard shortcuts" onClose={onClose}>
      <dl className="shortcut-list">
        {SHORTCUTS.map(([keys, label]) => (
          <div key={label} style={{ display: 'contents' }}>
            <dt>
              {keys.map((k, i) => (
                <span key={k}>
                  {i > 0 && <span className="muted small"> then </span>}
                  <kbd>{k}</kbd>
                </span>
              ))}
            </dt>
            <dd>{label}</dd>
          </div>
        ))}
      </dl>
      <div className="modal-actions">
        <button type="button" className="btn btn-primary" onClick={onClose} data-autofocus>
          Got it
        </button>
      </div>
    </Modal>
  )
}
