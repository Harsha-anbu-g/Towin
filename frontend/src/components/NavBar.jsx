import { useState, useEffect, useRef } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Home, MessageCircle, User, Users, UsersRound, ShieldCheck, HelpCircle, Gamepad2, LogOut, Siren, Plus, Moon, HeartHandshake, ScrollText } from 'lucide-react';
import { useAuth } from '../context/useAuth';
import { useToast } from '../context/useToast';
import { useTheme } from '../context/useTheme';
import ConfirmDialog from './ConfirmDialog';
import api from '../api/axios';
import { sendSos } from '../api/emergency';
import { useSosCountdown } from '../lib/useSosCountdown';
import { SOS_NOTICE_MS, sosFailedMessage, sosSentMessage } from '../lib/sosOutcome';
import { tr } from '../i18n';
import LanguagePicker from './LanguagePicker';

const SF = `-apple-system, 'SF Pro Text', system-ui, sans-serif`;
const SFD = `-apple-system, 'SF Pro Display', system-ui, sans-serif`;

// Visual half of the night-mode switch. The row button carries the
// role="switch" semantics; this is decoration only.
function SwitchTrack({ on }) {
  return (
    <span aria-hidden="true" style={{
      display: 'inline-flex', alignItems: 'center', flexShrink: 0,
      width: 40, height: 24, padding: 3, borderRadius: 9999,
      background: on ? 'var(--blue)' : 'var(--slate-soft)',
      transition: 'background 160ms cubic-bezier(0.23, 1, 0.32, 1)',
    }}>
      <span style={{
        width: 18, height: 18, borderRadius: '50%', background: 'var(--canvas)',
        transform: on ? 'translateX(16px)' : 'translateX(0)',
        transition: 'transform 160ms cubic-bezier(0.23, 1, 0.32, 1)',
      }} />
    </span>
  );
}

export default function NavBar() {
  const { user, logout } = useAuth();
  const { toast } = useToast();
  const { theme, toggleTheme } = useTheme();
  const nightOn = theme === 'dark';
  const { pathname } = useLocation();
  const [sosSent, setSosSent] = useState(false);
  const [sending, setSending] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [accountOpen, setAccountOpen] = useState(false);
  const [confirmSignOut, setConfirmSignOut] = useState(false);
  // The beta banner sits above the nav, so the nav isn't always at viewport
  // top — measure its real bottom edge to anchor the mobile drawer below it.
  const navRef = useRef(null);
  const accountRef = useRef(null);
  const [drawerTop, setDrawerTop] = useState(60);
  // Collapse to the hamburger drawer below 1024px — the desktop rail
  // (logo + core links + Trust pill + SOS + account) needs ~1000px to fit.
  const [isMobile, setIsMobile] = useState(window.innerWidth <= 1024);

  const isElder = user?.role === 'ELDER' || user?.role === 'BOTH';
  const isFamilyRole = user?.role === 'FAMILY';
  const [unread, setUnread] = useState(0);
  // Non-FAMILY users who are someone's linked family also get the Family
  // Home entry (US-012) — checked once per mount.
  const [hasFamilySideLink, setHasFamilySideLink] = useState(false);
  const showFamilyHome = isFamilyRole || hasFamilySideLink;

  useEffect(() => {
    const onResize = () => setIsMobile(window.innerWidth <= 1024);
    window.addEventListener('resize', onResize);
    return () => window.removeEventListener('resize', onResize);
  }, []);

  // Close menus on route change
  useEffect(() => { setMenuOpen(false); setAccountOpen(false); }, [pathname]);

  // Close the account dropdown on outside click or Esc
  useEffect(() => {
    if (!accountOpen) return;
    const onClick = (e) => { if (accountRef.current && !accountRef.current.contains(e.target)) setAccountOpen(false); };
    const onKey = (e) => { if (e.key === 'Escape') setAccountOpen(false); };
    document.addEventListener('mousedown', onClick);
    window.addEventListener('keydown', onKey);
    return () => { document.removeEventListener('mousedown', onClick); window.removeEventListener('keydown', onKey); };
  }, [accountOpen]);

  // Esc closes the open mobile drawer — user control & freedom (H3/H7)
  useEffect(() => {
    if (!menuOpen) return;
    const onKey = (e) => { if (e.key === 'Escape') setMenuOpen(false); };
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [menuOpen]);

  // Anchor the drawer to the nav's actual bottom (banner may sit above it).
  useEffect(() => {
    if (!menuOpen) return;
    const measure = () => {
      if (navRef.current) setDrawerTop(Math.round(navRef.current.getBoundingClientRect().bottom));
    };
    measure();
    window.addEventListener('resize', measure);
    return () => window.removeEventListener('resize', measure);
  }, [menuOpen]);

  useEffect(() => {
    if (!user || isFamilyRole) return;
    api.get('/family/links')
      .then(r => setHasFamilySideLink((r.data?.activeLinks || []).some(l => !l.iAmElder)))
      .catch(() => {});
  }, [user, isFamilyRole]);

  useEffect(() => {
    if (!user) return;
    const fetch = () => api.get('/messages/unread-count').then(r => setUnread(r.data)).catch(() => {});
    fetch();
    const id = setInterval(fetch, 30000);
    return () => clearInterval(id);
  }, [user]);

  async function triggerSos() {
    setSending(true);
    try {
      const sent = sosSentMessage(await sendSos());
      if (sent.ok) {
        setSosSent(true);
        setTimeout(() => setSosSent(false), 5000);
        toast.success(sent.text, { duration: SOS_NOTICE_MS });
      } else {
        // Not everyone was reached. Say exactly who, instead of "Help sent".
        toast.warn(sent.text, { duration: SOS_NOTICE_MS });
      }
    } catch (err) {
      setSosSent(false);
      toast.error(sosFailedMessage(err), { duration: SOS_NOTICE_MS });
    }
    finally { setSending(false); }
  }

  // ISSUE-002: a stray tap must not alarm contacts — first press arms a short
  // cancel window, a second press cancels, and only the countdown expiring sends.
  const { countdown: sosCountdown, press: pressSos } = useSosCountdown(triggerSos);

  const NavLink = ({ to, label, icon: Icon }) => {
    const active = pathname === to || pathname.startsWith(to + '/');
    return (
      <Link to={to} style={{
        display: 'flex', alignItems: 'center', gap: '8px',
        fontSize: '16px', fontFamily: SF,
        fontWeight: active ? 600 : 500,
        color: active ? 'var(--blue-deep)' : 'var(--ink-slate)',
        textDecoration: 'none',
        padding: '10px 16px',
        minHeight: '44px', // elderly-first tap-target floor
        borderRadius: '10px',
        background: active ? 'rgba(79,163,206,0.08)' : 'transparent',
        transition: 'color 0.12s, background 0.12s',
        whiteSpace: 'nowrap',
      }}>
        {Icon && <Icon size={18} strokeWidth={active ? 2.4 : 2} aria-hidden="true" />}
        {label}
      </Link>
    );
  };

  // Mobile menu link
  const MenuLink = ({ to, label, icon: Icon }) => {
    const active = pathname === to || pathname.startsWith(to + '/');
    return (
      <Link to={to} onClick={() => setMenuOpen(false)} style={{
        display: 'flex', alignItems: 'center', justifyContent: 'space-between',
        padding: '16px 0',
        borderBottom: '1px solid var(--hairline)',
        fontSize: '17px', fontFamily: SF,
        fontWeight: active ? 700 : 500,
        color: active ? 'var(--blue-deep)' : 'var(--ink)',
        textDecoration: 'none',
      }}>
        <span style={{ display: 'inline-flex', alignItems: 'center', gap: '14px' }}>
          {Icon && <Icon size={22} strokeWidth={active ? 2.4 : 2} aria-hidden="true" />}
          {label}
        </span>
        {active && <span style={{ width: 6, height: 6, borderRadius: '50%', background: 'var(--blue)' }} />}
      </Link>
    );
  };

  const DrawerGap = () => <div aria-hidden="true" style={{ height: '16px' }} />;

  // One row of the desktop account menu.
  const AccountLink = ({ to, label, icon: Icon }) => (
    <Link to={to} role="menuitem" onClick={() => setAccountOpen(false)} style={{
      display: 'flex', alignItems: 'center', gap: '10px', minHeight: '44px',
      padding: '10px 12px', borderRadius: '10px', textDecoration: 'none',
      color: 'var(--ink)', fontSize: '16px', fontWeight: 500, fontFamily: SF,
    }}
      onMouseEnter={e => { e.currentTarget.style.background = 'var(--surface)'; }}
      onMouseLeave={e => { e.currentTarget.style.background = 'transparent'; }}
    >
      <Icon size={18} strokeWidth={2} aria-hidden="true" />{label}
    </Link>
  );

  const trustActive = pathname === '/trust';

  return (
    <>
      <nav ref={navRef} style={{
        background: 'var(--canvas)',
        height: '60px',
        display: 'flex',
        alignItems: 'center',
        padding: '0 20px',
        position: 'sticky',
        top: 0,
        zIndex: 'var(--z-nav)',
        borderBottom: '1px solid var(--border)',
      }}>
        {/* Brand */}
        <Link to="/dashboard" style={{
          fontSize: '21px', fontWeight: 600, fontFamily: SFD,
          letterSpacing: '-0.374px', color: 'var(--green-deep)',
          textDecoration: 'none', flexShrink: 0,
          display: 'inline-flex', alignItems: 'center', gap: '8px',
          justifyContent: 'center',
          minHeight: '44px', minWidth: '44px', // elderly-first tap-target floor
          marginRight: isMobile ? 0 : '32px',
        }}>
          <img src="/logo.png" alt={tr('Towinly logo')} style={{ width: 38, height: 38, objectFit: 'contain' }} />
          {!isMobile && tr('Towinly')}
        </Link>

        {/* Desktop nav */}
        {!isMobile && (
          <div style={{ display: 'flex', alignItems: 'center', gap: '2px', flex: 1 }}>
            <NavLink to="/dashboard" label={tr('Dashboard')} icon={Home} />
            <div style={{ position: 'relative', display: 'inline-flex' }}>
              <NavLink to="/messages" label={tr('Messages')} icon={MessageCircle} />
              {unread > 0 && (
                <span style={{
                  /* hangs off the pill's corner — at the 13px floor the badge
                     covered the end of the "Messages" label when inset */
                  position: 'absolute', top: '-2px', right: '-4px',
                  background: 'var(--red-deep)', color: '#fff',
                  fontSize: '13px', fontWeight: 700, fontFamily: SF,
                  borderRadius: '9999px', padding: '1px 6px',
                  minWidth: '16px', textAlign: 'center', pointerEvents: 'none',
                }}>{unread > 99 ? '99+' : unread}</span>
              )}
            </div>
            {/* Her own boxes sit beside Messages rather than in the account menu:
                the card at the foot of the dashboard was several screens down for
                an elder with a few helpers, and a door nobody finds is not a door
                (user call 2026-07-31). */}
            {isElder && <NavLink to="/what-i-pass-on" label={tr('My boxes')} icon={ScrollText} />}
            {/* Family members are watchers, not earners — no Trust Score for them (user call 2026-07-19). */}
            {!isFamilyRole && (<>
            <div style={{ width: '1px', height: '22px', background: 'var(--border)', margin: '0 8px' }} />
            <Link to="/trust" className={trustActive ? 'trust-chip-active' : undefined} style={{
              display: 'flex', alignItems: 'center', gap: '7px',
              fontSize: '16px', fontFamily: SF, fontWeight: 600,
              /* US-004: gold-deep chip — AA text in both states/themes;
                 active text color lives in .trust-chip-active (CSS themes it).
                 No fill when inactive — the wash background read badly (user
                 call 2026-07-26); the gold border alone marks the chip. */
              color: trustActive ? undefined : 'var(--gold-deep)',
              background: trustActive ? 'var(--gold-deep)' : 'transparent',
              border: `1.5px solid ${trustActive ? 'var(--gold-deep)' : 'var(--gold-line)'}`,
              borderRadius: '9999px', padding: '6px 16px',
              minHeight: '44px', // elderly-first tap-target floor
              textDecoration: 'none', transition: 'all 0.15s', whiteSpace: 'nowrap',
            }}>
              <ShieldCheck size={17} strokeWidth={2.2} aria-hidden="true" />
              {tr('Trust Score')}
            </Link>
            </>)}
          </div>
        )}

        {/* Desktop right actions */}
        {!isMobile && (
          <div style={{ display: 'flex', alignItems: 'center', gap: '28px' }}>
            {isElder && (
              <button onClick={pressSos} disabled={sending}
                title={sosCountdown != null
                  ? tr('Tap again to cancel before it sends')
                  : tr('Send an urgent alert to all your emergency contacts')}
                aria-label={sosCountdown != null
                  ? tr('Cancel SOS — it sends in {sosCountdown} seconds', { sosCountdown })
                  : tr('Send SOS alert to your emergency contacts')}
                style={{
                fontSize: '16px', fontWeight: 700, fontFamily: SF,
                padding: '10px 22px', minHeight: '44px', borderRadius: '9999px', border: 'none',
                cursor: sending ? 'not-allowed' : 'pointer',
                background: sosSent ? 'var(--blue)' : sending ? '#7a2a2a' : '#9b3535',
                color: '#fff', opacity: sending ? 0.7 : 1,
              }}>{sosCountdown != null ? tr('Sending in {sosCountdown} — tap to cancel', { sosCountdown })
                  : sosSent ? tr('Help sent') : sending ? tr('Sending…') : tr('SOS')}</button>
            )}

            {/* Account circle — Profile & Log out live here */}
            <div ref={accountRef} style={{ position: 'relative' }}>
              <button onClick={() => setAccountOpen(o => !o)}
                aria-label={tr('Account menu')} aria-haspopup="true" aria-expanded={accountOpen}
                style={{
                  width: '44px', height: '44px', borderRadius: '50%', border: 'none',
                  cursor: 'pointer', background: 'var(--action-fill)', color: 'var(--action-ink)',
                  fontSize: '16px', fontWeight: 600, fontFamily: SF,
                  display: 'flex', alignItems: 'center', justifyContent: 'center',
                }}>
                <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
                  <circle cx="12" cy="8" r="4" />
                  <path d="M12 14c-4.4 0-8 2.7-8 6v2h16v-2c0-3.3-3.6-6-8-6z" />
                </svg>
              </button>
              {accountOpen && (
                <div role="menu" style={{
                  position: 'absolute', top: '52px', right: 0,
                  background: 'var(--canvas)', borderRadius: '14px',
                  border: '1px solid var(--border)', boxShadow: 'var(--shadow-menu)',
                  padding: '8px', minWidth: '210px', zIndex: 'var(--z-menu)',
                }}>
                  <div style={{ padding: '8px 12px 10px', borderBottom: '1px solid var(--hairline)', marginBottom: '6px' }}>
                    <p style={{ fontSize: '16px', fontWeight: 600, color: 'var(--ink)', margin: 0, fontFamily: SF }}>
                      {user?.name || tr('Your account')}
                    </p>
                    {user?.username && (
                      <p style={{ fontSize: '14px', color: 'var(--ink-4)', margin: '2px 0 0' }}>@{user.username}</p>
                    )}
                  </div>
                  <AccountLink to="/profile" label={tr('Profile')} icon={User} />
                  {isElder && <AccountLink to="/family" label={tr('My Family')} icon={Users} />}
                  {showFamilyHome && <AccountLink to="/family-home" label={tr('Family Home')} icon={HeartHandshake} />}
                  {isElder && <AccountLink to="/emergency-contacts" label={tr('Emergency Contacts')} icon={Siren} />}
                  <AccountLink to="/reunion" label={tr('Reunion')} icon={UsersRound} />
                  {/* Peekaboo and Guide live here, not in the top bar: they are
                      occasional, and in the bar they sat in one cluster with SOS
                      (Hick: fewer top-level choices; proximity: a game does not
                      belong beside the emergency button). */}
                  <div aria-hidden="true" style={{ height: '1px', background: 'var(--hairline)', margin: '6px 0' }} />
                  <AccountLink to="/game" label={tr('Peekaboo')} icon={Gamepad2} />
                  <AccountLink to="/how-it-works" label={tr('Guide')} icon={HelpCircle} />
                  <button role="switch" aria-checked={nightOn} onClick={toggleTheme} style={{
                    display: 'flex', width: '100%', alignItems: 'center', justifyContent: 'space-between',
                    minHeight: '44px', padding: '10px 12px', borderRadius: '10px',
                    background: 'none', border: 'none', cursor: 'pointer',
                    color: 'var(--ink)', fontSize: '16px', fontWeight: 500, fontFamily: SF,
                  }}
                    onMouseEnter={e => { e.currentTarget.style.background = 'var(--surface)'; }}
                    onMouseLeave={e => { e.currentTarget.style.background = 'transparent'; }}
                  >
                    <span style={{ display: 'inline-flex', alignItems: 'center', gap: '10px' }}>
                      <Moon size={18} strokeWidth={2} aria-hidden="true" />{tr('Night mode')}
                    </span>
                    <SwitchTrack on={nightOn} />
                  </button>
                  <LanguagePicker align="start" style={{ padding: '2px 4px' }} />
                  <button role="menuitem" onClick={() => { setAccountOpen(false); setConfirmSignOut(true); }} style={{
                    display: 'flex', width: '100%', alignItems: 'center', gap: '10px',
                    padding: '10px 12px', borderRadius: '10px', background: 'none', border: 'none',
                    cursor: 'pointer', color: 'var(--ink-3)', fontSize: '16px', fontWeight: 500,
                    fontFamily: SF, textAlign: 'left',
                  }}
                    onMouseEnter={e => { e.currentTarget.style.background = 'var(--surface)'; }}
                    onMouseLeave={e => { e.currentTarget.style.background = 'transparent'; }}
                  >
                    <LogOut size={18} strokeWidth={2} aria-hidden="true" />{tr('Log out')}
                  </button>
                </div>
              )}
            </div>
          </div>
        )}

        {/* Mobile right — unread badge + SOS + hamburger */}
        {isMobile && (
          <div style={{ marginLeft: 'auto', display: 'flex', alignItems: 'center', gap: '18px' }}>
            {/* Messages — always a one-tap icon on mobile (not just when there's
                an unread badge); the count rides on top when there is one. */}
            <Link
              to="/messages"
              aria-label={unread > 0 ? tr('Messages, {unread} unread', { unread }) : tr('Messages')}
              style={{
                position: 'relative', textDecoration: 'none',
                display: 'flex', alignItems: 'center', justifyContent: 'center',
                minWidth: '44px', minHeight: '44px',
                color: pathname.startsWith('/messages') ? 'var(--blue-deep)' : 'var(--ink)',
              }}
            >
              <MessageCircle size={24} strokeWidth={2} aria-hidden="true" />
              {unread > 0 && (
                <span style={{
                  position: 'absolute', top: '6px', right: '4px',
                  background: 'var(--red-deep)', color: '#fff', fontSize: '13px',
                  fontWeight: 700, fontFamily: SF, borderRadius: '9999px',
                  padding: '1px 5px', minWidth: '16px', textAlign: 'center',
                  lineHeight: 1.5, pointerEvents: 'none',
                }}>{unread > 99 ? '99+' : unread}</span>
              )}
            </Link>
            {isElder && (
              <button onClick={pressSos} disabled={sending}
                title={sosCountdown != null
                  ? tr('Tap again to cancel before it sends')
                  : tr('Send an urgent alert to all your emergency contacts')}
                aria-label={sosCountdown != null
                  ? tr('Cancel SOS — it sends in {sosCountdown} seconds', { sosCountdown })
                  : tr('Send SOS alert to your emergency contacts')}
                style={{
                fontSize: '14px', fontWeight: 700, fontFamily: SF,
                padding: '7px 16px', minHeight: '44px', borderRadius: '9999px', border: 'none',
                cursor: sending ? 'not-allowed' : 'pointer',
                background: sosSent ? 'var(--blue)' : '#9b3535',
                color: '#fff',
              }}>{sosCountdown != null ? tr('Cancel · {sosCountdown}', { sosCountdown }) : sosSent ? tr('Sent') : tr('SOS')}</button>
            )}
            <button
              onClick={() => setMenuOpen(o => !o)}
              aria-label={tr('Menu')}
              style={{
                background: 'none', border: 'none', cursor: 'pointer',
                minWidth: '44px', minHeight: '44px', padding: '8px',
                display: 'flex', flexDirection: 'column', gap: '5px',
                alignItems: 'center', justifyContent: 'center',
              }}
            >
              <span style={{ display: 'block', width: 22, height: 2, background: menuOpen ? 'var(--blue)' : 'var(--ink)', borderRadius: 2, transition: 'all 0.2s', transform: menuOpen ? 'rotate(45deg) translateY(7px)' : 'none' }} />
              <span style={{ display: 'block', width: 22, height: 2, background: menuOpen ? 'transparent' : 'var(--ink)', borderRadius: 2, transition: 'all 0.2s' }} />
              <span style={{ display: 'block', width: 22, height: 2, background: menuOpen ? 'var(--blue)' : 'var(--ink)', borderRadius: 2, transition: 'all 0.2s', transform: menuOpen ? 'rotate(-45deg) translateY(-7px)' : 'none' }} />
            </button>
          </div>
        )}
      </nav>

      {/* Mobile drawer */}
      {isMobile && menuOpen && (
        <>
          {/* Backdrop */}
          <div onClick={() => setMenuOpen(false)} style={{
            position: 'fixed', inset: 0, background: 'var(--scrim)',
            zIndex: 'var(--z-scrim)', top: drawerTop,
          }} />
          {/* Drawer */}
          <div style={{
            position: 'fixed', top: drawerTop, left: 0, right: 0,
            background: 'var(--canvas)', zIndex: 'var(--z-drawer)',
            padding: '0 24px 24px',
            borderBottom: '1px solid var(--border)',
            boxShadow: '0 8px 24px rgba(0,0,0,0.1)',
          }}>
            {/* Three groups with space between them, so ten rows read as three
                short lists: everyday, your people and safety, then extras. */}
            <MenuLink to="/dashboard" label={tr('Dashboard')} icon={Home} />
            <MenuLink to="/messages" label={tr('Messages') + (unread > 0 ? ` (${unread})` : '')} icon={MessageCircle} />
            {!isFamilyRole && <MenuLink to="/trust" label={tr('Trust Score')} icon={ShieldCheck} />}
            <MenuLink to="/profile" label={tr('Profile')} icon={User} />
            {(isElder || showFamilyHome) && <DrawerGap />}
            {isElder && <MenuLink to="/family" label={tr('My Family')} icon={Users} />}
            {isElder && <MenuLink to="/what-i-pass-on" label={tr('My boxes')} icon={ScrollText} />}
            {showFamilyHome && <MenuLink to="/family-home" label={tr('Family Home')} icon={HeartHandshake} />}
            {isElder && <MenuLink to="/emergency-contacts" label={tr('Emergency Contacts')} icon={Siren} />}
            <MenuLink to="/reunion" label={tr('Reunion')} icon={UsersRound} />
            <DrawerGap />
            <MenuLink to="/game" label={tr('Peekaboo')} icon={Gamepad2} />
            <MenuLink to="/how-it-works" label={tr('Guide')} icon={HelpCircle} />
            <button role="switch" aria-checked={nightOn} onClick={toggleTheme} style={{
              display: 'flex', width: '100%', alignItems: 'center', justifyContent: 'space-between',
              padding: '16px 0', border: 'none',
              borderBottom: '1px solid var(--hairline)',
              fontSize: '17px', fontFamily: SF, fontWeight: 500,
              color: 'var(--ink)', background: 'none',
              cursor: 'pointer', textAlign: 'left',
            }}>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: '14px' }}>
                <Moon size={22} strokeWidth={2} aria-hidden="true" />{tr('Night mode')}
              </span>
              <SwitchTrack on={nightOn} />
            </button>
            <LanguagePicker align="start" style={{ padding: '8px 0', borderBottom: '1px solid var(--hairline)' }} />
            <button onClick={() => { setMenuOpen(false); setConfirmSignOut(true); }} style={{
              display: 'block', width: '100%', textAlign: 'left',
              padding: '16px 0', marginTop: '4px',
              fontSize: '17px', fontFamily: SF, fontWeight: 500,
              color: 'var(--ink-3)', background: 'none', border: 'none',
              cursor: 'pointer',
            }}>{tr('Log out')}</button>
          </div>
        </>
      )}

      <ConfirmDialog
        open={confirmSignOut}
        title={tr('Log out of Towinly?')}
        message={tr('You can log back in any time with your email and password.')}
        confirmLabel={tr('Log Out')}
        cancelLabel={tr('Stay Logged In')}
        onConfirm={() => { setConfirmSignOut(false); logout(); }}
        onCancel={() => setConfirmSignOut(false)}
      />
    </>
  );
}
