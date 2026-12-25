import { useEffect } from 'react';
import { ACTIVITY_EVENT } from '../utils/activityEvents.js';

export default function useActivityRefresh(refresh) {
  useEffect(() => {
    let timer;
    function schedule() {
      if (document.visibilityState === 'hidden') return;
      clearTimeout(timer);
      timer = setTimeout(refresh, 150);
    }
    window.addEventListener(ACTIVITY_EVENT, schedule);
    window.addEventListener('focus', schedule);
    document.addEventListener('visibilitychange', schedule);
    return () => {
      clearTimeout(timer);
      window.removeEventListener(ACTIVITY_EVENT, schedule);
      window.removeEventListener('focus', schedule);
      document.removeEventListener('visibilitychange', schedule);
    };
  }, [refresh]);
}
