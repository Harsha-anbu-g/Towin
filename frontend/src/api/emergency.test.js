// The website gave the SOS request no time limit, so a stalled connection left
// the button on "Sending…" with nothing to read. The phone app has always
// given up after fifteen seconds and said so.
import { describe, it, expect, vi, beforeEach } from 'vitest'
import api from './axios'
import { sendSos, SOS_TIMEOUT_MS } from './emergency'

vi.mock('./axios', () => ({ default: { post: vi.fn() } }))

describe('sendSos', () => {
  beforeEach(() => vi.clearAllMocks())

  it('gives up after fifteen seconds instead of waiting for ever', async () => {
    api.post.mockResolvedValue({ data: {} })

    await sendSos()

    expect(SOS_TIMEOUT_MS).toBe(15000)
    expect(api.post).toHaveBeenCalledWith('/emergency/sos', null, { timeout: 15000 })
  })

  it('returns who was reached', async () => {
    const outcome = { contactsTexted: 1, contactsTotal: 2, familyAlerted: true }
    api.post.mockResolvedValue({ data: outcome })

    await expect(sendSos()).resolves.toEqual(outcome)
  })

  it('passes a refusal or a dead connection on to the caller', async () => {
    const dead = new Error('timeout of 15000ms exceeded')
    api.post.mockRejectedValue(dead)

    await expect(sendSos()).rejects.toBe(dead)
  })
})
