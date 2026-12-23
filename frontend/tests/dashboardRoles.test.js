import test from 'node:test';
import assert from 'node:assert/strict';
import { dashboardRoles } from '../src/config/dashboardRoles.js';
import { USER_ROLES } from '../src/auth/user.js';
import { navigation } from '../src/config/navigation.js';

test('each backend role has a distinct dashboard and valid workspace links', () => {
  assert.deepEqual(Object.keys(dashboardRoles).sort(), [...USER_ROLES].sort());
  assert.equal(new Set(Object.values(dashboardRoles).map((item) => item.title)).size, 3);
  for (const config of Object.values(dashboardRoles)) {
    assert.ok(config.actions.length);
    for (const action of config.actions) assert.ok(navigation.some((item) => item.to === action.to));
  }
});
