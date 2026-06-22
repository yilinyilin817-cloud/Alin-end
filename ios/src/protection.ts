const _0x1a2b = ['__ALIN_INTEGRITY__'];
const _0x3c4d = Date.now();

function _devToolsDetect(): boolean {
  const threshold = 160;
  const start = performance.now();
  debugger;
  const end = performance.now();
  if (end - start > threshold) return true;

  if (typeof (window as any).__REACT_DEVTOOLS_GLOBAL_HOOK__ !== 'undefined') return true;

  const widthThreshold = window.outerWidth - window.innerWidth > threshold;
  const heightThreshold = window.outerHeight - window.innerHeight > threshold;
  if (widthThreshold || heightThreshold) return true;

  return false;
}

function _debugTrap() {
  const trap = new Function('debugger');
  setInterval(() => {
    try {
      trap();
    } catch {}
  }, 1000 + Math.random() * 2000);
}

function _overrideConsole() {
  const noop = () => {};
  const methods = ['log', 'info', 'debug', 'warn', 'error', 'table', 'trace', 'dir', 'group', 'groupEnd'] as const;
  methods.forEach(m => {
    try {
      (console as any)[m] = noop;
    } catch {}
  });
}

function _blockDevToolsKeys() {
  document.addEventListener('keydown', (e) => {
    if (e.key === 'F12') {
      e.preventDefault();
      return false;
    }
    if (e.ctrlKey && e.shiftKey && (e.key === 'I' || e.key === 'i' || e.key === 'J' || e.key === 'j' || e.key === 'C' || e.key === 'c')) {
      e.preventDefault();
      return false;
    }
    if (e.ctrlKey && (e.key === 'u' || e.key === 'U' || e.key === 's' || e.key === 'S')) {
      e.preventDefault();
      return false;
    }
    return true;
  });
}

function _integrityCheck() {
  const stored = sessionStorage.getItem(_0x1a2b[0]);
  if (stored) {
    const elapsed = Date.now() - parseInt(stored);
    if (elapsed < 100) {
      document.body.innerHTML = '';
      window.location.reload();
      return;
    }
  }
  sessionStorage.setItem(_0x1a2b[0], String(_0x3c4d));
}

function _obfuscateGlobals() {
  try {
    Object.defineProperty(window, '__ALIN_PROTECTED__', {
      value: true,
      writable: false,
      configurable: false,
    });
  } catch {}

  try {
    const origToString = Function.prototype.toString;
    Function.prototype.toString = function() {
      if (this === Function.prototype.toString) return 'function toString() { [native code] }';
      return origToString.call(this);
    };
  } catch {}
}

function _detectProxy() {
  try {
    const check = { _: 0 };
    const handler: ProxyHandler<any> = {
      set() { return false; },
      get() { return undefined; },
    };
    new Proxy(check, handler);
  } catch {
    return true;
  }
  return false;
}

export function initProtection() {
  if (typeof window === 'undefined') return;

  try {
    _integrityCheck();
    _blockDevToolsKeys();
    _obfuscateGlobals();
    _debugTrap();

    if (import.meta.env.PROD) {
      _overrideConsole();

      let warned = false;
      setInterval(() => {
        if (_devToolsDetect() && !warned) {
          warned = true;
          console.clear();
        }
      }, 3000);
    }
  } catch {}
}
