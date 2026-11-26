// The SOS decision table: the same file the server test reads
// (backend/src/test/resources/sos/decision-table.json). The server test proves
// the server sends each of these answers. The button tests hand the very same
// answers to the real buttons. Neither side keeps a copy of its own to drift.
import { readFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import path from 'node:path'

const tableFile = path.resolve(
  path.dirname(fileURLToPath(import.meta.url)),
  '../../../backend/src/test/resources/sos/decision-table.json'
)

export const sosTable = JSON.parse(readFileSync(tableFile, 'utf8'))

// What axios does with an answer: a 2xx resolves, anything else rejects with
// the answer on error.response.
export const asAxios = ({ status, body }) =>
  status >= 200 && status < 300
    ? Promise.resolve({ status, data: body })
    : Promise.reject(
        Object.assign(new Error(`Request failed with status code ${status}`), {
          response: { status, data: body },
        })
      )

// The sentence the website shows for each "told" in the table.
export const WEBSITE_SAYS = {
  'all contacts texted': () =>
    'SOS sent to all emergency contacts. If no one calls you back in a few minutes, call them.',
  'some contacts texted': ({ contactsTexted, contactsTotal }) =>
    `SOS sent to ${contactsTexted} of your ${contactsTotal} emergency contacts. Call them to be sure.`,
  'family only': () =>
    'Your family will see your alert in Towinly. No text message was sent. If it is urgent, call them now.',
  'nobody on file': () =>
    'You have no emergency contacts yet, so no one was alerted. Please call your local emergency number.',
  'texts failed': () => 'Could not send SOS. Please call your emergency contact directly.',
}
