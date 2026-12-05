export function canUseDeviceNotification(): boolean {
  return typeof window !== 'undefined' && 'Notification' in window;
}

export function getNotificationPermission(): NotificationPermission | 'unsupported' {
  if (!canUseDeviceNotification()) return 'unsupported';
  return Notification.permission;
}

export async function showDeviceNotification(
  title: string,
  body: string,
  onClick?: () => void,
): Promise<void> {
  if (!canUseDeviceNotification() || Notification.permission !== 'granted') return;

  // Android Chrome requires ServiceWorkerRegistration.showNotification instead of new Notification()
  if ('serviceWorker' in navigator) {
    try {
      const reg = await navigator.serviceWorker.getRegistration();
      if (reg && typeof reg.showNotification === 'function') {
        await reg.showNotification(title, {
          body,
          tag: 'agro-stock',
          icon: '/notif-warehouse.svg',
          badge: '/notif-warehouse.svg',
        });
        return;
      }
    } catch {
      // Fallback to standard Notification below
    }
  }

  try {
    const n = new Notification(title, {
      body,
      tag: 'agro-stock',
      icon: '/notif-warehouse.svg',
    });
    n.onclick = () => {
      window.focus();
      onClick?.();
      n.close();
    };
  } catch {
    // Ignore on platforms restricting Notification constructor
  }
}

export function playReminderBeep(enabled: boolean): void {
  if (!enabled || typeof window === 'undefined') return;
  try {
    const AudioCtx =
      window.AudioContext ||
      (window as unknown as { webkitAudioContext?: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return;
    const ctx = new AudioCtx();
    [880, 1175].forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      const start = ctx.currentTime + i * 0.14;
      osc.type = 'sine';
      osc.frequency.value = freq;
      gain.gain.setValueAtTime(0, start);
      gain.gain.linearRampToValueAtTime(0.12, start + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, start + 0.28);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(start);
      osc.stop(start + 0.3);
    });
    window.setTimeout(() => void ctx.close(), 900);
  } catch {
    // Ignore audio context block
  }
}
