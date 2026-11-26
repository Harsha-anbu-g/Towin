// The SOS request as one named function, so both SOS buttons send it the same way.
import api from './axios';

// A stalled connection must end in a message, not an endless "Sending…".
// Same limit the phone app gives every request (its src/api/client.js).
export const SOS_TIMEOUT_MS = 15000;

/**
 * Send an SOS for the signed-in person: text their emergency contacts and
 * alert their family in Towinly.
 * @returns {Promise<{contactsTexted: number, contactsTotal: number, familyAlerted: boolean}>}
 *   who was reached. Rejects when nobody was, and when no answer came in time.
 */
export async function sendSos() {
  const res = await api.post('/emergency/sos', null, { timeout: SOS_TIMEOUT_MS });
  return res.data;
}
