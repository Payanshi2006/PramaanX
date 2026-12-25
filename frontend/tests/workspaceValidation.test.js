import test from 'node:test';
import assert from 'node:assert/strict';
import { validateInstitution, validateApplication } from '../src/utils/workspaceValidation.js';

const institution = { name: 'Example Institute', aicteCode: '1-1234567890', state: 'Delhi', city: 'New Delhi', email: 'contact@example.edu' };
const application = { title: 'Approval renewal', institutionId: '7', academicYear: '2026-2027', description: '' };

test('institution profile validates required values, email and length limits', () => {
  assert.deepEqual(validateInstitution(institution), {});
  assert.equal(Object.keys(validateInstitution({})).length, 5);
  assert.ok(validateInstitution({ ...institution, email: 'not an email' }).email);
  assert.ok(validateInstitution({ ...institution, name: 'x'.repeat(181) }).name);
});

test('applications require a known institution, valid title and consecutive academic years', () => {
  assert.deepEqual(validateApplication(application, [{ id: 7 }]), {});
  assert.ok(validateApplication({ ...application, title: ' ' }, [{ id: 7 }]).title);
  assert.ok(validateApplication(application, [{ id: 8 }]).institutionId);
  for (const year of ['', '2026/2027', '2026-2028', 'abcd-efgh']) assert.ok(validateApplication({ ...application, academicYear: year }, [{ id: 7 }]).academicYear);
  assert.ok(validateApplication({ ...application, description: 'x'.repeat(1001) }, [{ id: 7 }]).description);
});
