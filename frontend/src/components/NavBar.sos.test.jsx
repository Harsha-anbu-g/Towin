// The SOS button in the navigation bar, pressed for real. The first tap arms a
// five second countdown, the alert goes when it runs out, and the outcome is
// shown as a notice. Each answer comes from the SOS decision table, the same
// file the server test proves the server sends.
import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest'
import { render, screen, fireEvent, act } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'

vi.mock('../api/axios', () => ({ default: { get: vi.fn(), post: vi.fn() } }))
vi.mock('../context/useAuth', () => ({
  useAuth: () => ({ user: { role: 'ELDER', name: 'Margaret', username: 'margaret' }, logout: vi.fn() }),
}))
vi.mock('../context/useTheme', () => ({
  useTheme: () => ({ theme: 'day', toggleTheme: vi.fn() }),
}))

import api from '../api/axios'
import NavBar from './NavBar'
import { ToastProvider } from '../context/ToastContext'
import { sosTable, asAxios, WEBSITE_SAYS } from '../test/sosDecisionTable'

const SOS_BUTTON = 'Send SOS alert to your emergency contacts'
const HELP_SENT = 'Help sent'
const COUNTDOWN_MS = 5000

const wait = (ms) => act(async () => { await vi.advanceTimersByTimeAsync(ms) })

// The real notice stack is mounted, so what the person reads is on the page.
const tapSos = (answer) => {
  api.post.mockImplementation(answer)
  render(<MemoryRouter><ToastProvider><NavBar /></ToastProvider></MemoryRouter>)
  fireEvent.click(screen.getByRole('button', { name: SOS_BUTTON }))
}

describe('the SOS button in the navigation bar', () => {
  beforeEach(() => {
    vi.clearAllMocks()
    vi.useFakeTimers()
    window.innerWidth = 1280 // the desktop bar, where the button reads "Help sent"
    api.get.mockResolvedValue({ data: 0 })
  })

  afterEach(() => {
    vi.useRealTimers()
    window.innerWidth = 1024
  })

  it.each(sosTable.boxes.map((box) => [box.box, box.told, box.answer]))('%s: the notice says "%s"', async (_box, told, answer) => {
    tapSos(() => asAxios(answer))
    await wait(COUNTDOWN_MS)

    expect(screen.getByText(WEBSITE_SAYS[told](answer.body))).toBeInTheDocument()
    // The button reads "Help sent" only when every contact was texted.
    expect(screen.queryAllByText(HELP_SENT)).toHaveLength(told === 'all contacts texted' ? 1 : 0)
    expect(api.post).toHaveBeenCalledWith('/emergency/sos', null, { timeout: 15000 })
  })

  it('never shows a wifi sign-in page that answered "OK" as help sent', async () => {
    tapSos(() => Promise.resolve({ status: 200, data: '<html>Sign in to this network</html>' }))
    await wait(COUNTDOWN_MS)

    expect(screen.getByText('Could not send SOS. Please call your emergency contact directly.')).toBeInTheDocument()
    expect(screen.queryByText(HELP_SENT)).not.toBeInTheDocument()
  })

  it('sends nothing when the button is tapped again during the countdown', async () => {
    tapSos(() => asAxios(sosTable.boxes[0].answer))
    await wait(2000)
    fireEvent.click(screen.getByRole('button', { name: /^Cancel SOS/ }))
    await wait(10000)

    expect(api.post).not.toHaveBeenCalled()
  })
})
