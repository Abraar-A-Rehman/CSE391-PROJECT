// Applies the saved (or operating-system) theme before the page paints, so dark mode does not flash white.
// It is a separate file, not inline, because the server's Content-Security-Policy only allows scripts from 'self'.
try {
  var t = localStorage.getItem('client-manager-theme')
  if (t !== 'light' && t !== 'dark') t = window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light'
  document.documentElement.dataset.theme = t
} catch {
  // localStorage blocked: React applies the OS theme once it loads.
}
