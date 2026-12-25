import { useCallback } from 'react';
import { useLocation, useSearchParams } from 'react-router-dom';

// Keep the list return context when a tab, document or audit page changes the URL.
export default function useWorkspaceParams() {
  const [params, setParams] = useSearchParams();
  const location = useLocation();
  const update = useCallback((next, options = {}) => setParams(next, { state: location.state, ...options }), [setParams, location.state]);
  return [params, update];
}
