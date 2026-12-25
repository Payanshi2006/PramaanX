import { useCallback, useEffect, useState } from 'react';

export default function useResource(load) {
  const [version, setVersion] = useState(0);
  const [state, setState] = useState({ load: null, version: -1, status: 'loading', data: null, error: null });
  useEffect(() => {
    const controller = new AbortController();
    let active = true;
    async function execute() {
      try {
        const data = await load(controller.signal);
        if (active) setState({ load, version, status: 'ready', data, error: null });
      } catch (error) {
        if (active && !controller.signal.aborted) setState({ load, version, status: 'error', data: null, error });
      }
    }
    execute();
    return () => { active = false; controller.abort(); };
  }, [load, version]);
  const retry = useCallback(() => setVersion((current) => current + 1), []);
  const current = state.load === load && state.version === version
    ? state : { status: 'loading', data: null, error: null };
  return { status: current.status, data: current.data, error: current.error, retry };
}
