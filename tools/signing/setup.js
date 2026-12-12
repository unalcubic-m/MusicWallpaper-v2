'use strict'
// No network or storage APIs. Only the encrypted backup is written to disk.
const bytes = s => new TextEncoder().encode(s)
const b64 = a => btoa(String.fromCharCode(...new Uint8Array(a)))
const un64 = s => Uint8Array.from(atob(s), c => c.charCodeAt(0))
const random = n => crypto.getRandomValues(new Uint8Array(n))
const hex = a => Array.from(new Uint8Array(a), n => n.toString(16).padStart(2, '0')).join('')
const rsa = {name: 'RSASSA-PKCS1-v1_5', hash: 'SHA-256'}

// DER wrappers for one fixed X.509 certificate profile. Web Crypto creates and signs the keys.
function der(tag, ...parts) {
  const body = parts.flatMap(p => Array.from(p))
  const n = body.length
  const length = n < 128 ? [n] : n < 256 ? [129, n] : [130, n >> 8, n & 255]
  return Uint8Array.of(tag, ...length, ...body)
}
const seq = (...fields) => der(48, ...fields)
async function identity() {
  const pair = await crypto.subtle.generateKey({
    ...rsa, modulusLength: 3072, publicExponent: Uint8Array.of(1, 0, 1)
  }, true, ['sign', 'verify'])
  const algorithm = seq(der(6, [42,134,72,134,247,13,1,1,11]), der(5, []))
  const name = seq(der(49, seq(der(6, [85,4,3]), der(12, bytes('MusicWallpaper Personal')))))
  const serial = random(16)
  serial[0] = (serial[0] & 127) || 1
  const dates = seq(der(23, bytes('260101000000Z')), der(24, bytes('20760101000000Z')))
  const publicKey = new Uint8Array(await crypto.subtle.exportKey('spki', pair.publicKey))
  const tbs = seq(der(160, der(2, [2])), der(2, serial), algorithm, name, dates, name, publicKey)
  const signature = await crypto.subtle.sign(rsa, pair.privateKey, tbs)
  const cert = seq(tbs, algorithm, der(3, [0], new Uint8Array(signature)))
  return b64(await crypto.subtle.exportKey('pkcs8', pair.privateKey)) + '.' + b64(cert)
}

async function backupKey(password, salt) {
  const source = await crypto.subtle.importKey('raw', bytes(password), 'PBKDF2', false, ['deriveKey'])
  return crypto.subtle.deriveKey(
    {name:'PBKDF2', hash:'SHA-256', iterations:600000, salt}, source,
    {name:'AES-GCM', length:256}, false, ['encrypt','decrypt'])
}
async function seal(secret, password) {
  const salt = random(16), iv = random(12)
  const data = await crypto.subtle.encrypt({name:'AES-GCM', iv}, await backupKey(password, salt), bytes(secret))
  return {version:1, salt:b64(salt), iv:b64(iv), data:b64(data)}
}
async function openBackup(backup, password) {
  if (backup.version !== 1) throw Error()
  const raw = await crypto.subtle.decrypt({name:'AES-GCM', iv:un64(backup.iv)},
    await backupKey(password, un64(backup.salt)), un64(backup.data))
  const value = new TextDecoder().decode(raw)
  if (!/^[A-Za-z0-9+/]+=*\.[A-Za-z0-9+/]+=*$/.test(value)) throw Error()
  return value
}

function setup() {
  const el = id => document.getElementById(id)
  let secret, backup, fingerprint
  function save() {
    const link = document.createElement('a')
    link.href = URL.createObjectURL(new Blob([JSON.stringify(backup)], {type:'application/json'}))
    link.download = 'MusicWallpaper-key-' + fingerprint.slice(0,12) + '.json'
    link.click()
    setTimeout(() => URL.revokeObjectURL(link.href), 60000)
  }
  async function prepare(existing) {
    const password = el('password').value
    const status = el('status')
    if (!crypto.subtle) { status.textContent = 'Open this page in a secure browser.'; return }
    if (!existing && (password.length < 14 || password !== el('confirmPassword').value)) {
      status.textContent = 'Use at least 14 characters and enter the same password twice.'
      return
    }
    el('generate').disabled = el('restore').disabled = true
    status.textContent = 'Working locally on this device…'
    try {
      if (existing) {
        const file = el('file').files[0]
        if (!file || file.size > 32768) throw Error()
        backup = JSON.parse(await file.text())
      } else {
        backup = await seal(await identity(), password)
      }
      secret = await openBackup(backup, password)
      fingerprint = hex(await crypto.subtle.digest('SHA-256', un64(secret.split('.')[1])))
      el('password').value = el('confirmPassword').value = ''
      el('fingerprint').textContent = fingerprint
      el('start').hidden = true
      el('ready').hidden = false
      status.textContent = existing ? 'Existing key restored.' : 'Your signing key is ready.'
      if (!existing) save()
    } catch {
      status.textContent = existing ? 'Check your backup and password.' : 'Unable to prepare your key. Try Chrome on Android.'
      el('generate').disabled = el('restore').disabled = false
    }
  }
  el('generate').onclick = () => prepare(false)
  el('restore').onclick = () => prepare(true)
  el('download').onclick = save
  el('copy').onclick = async () => {
    try {
      await navigator.clipboard.writeText(secret)
      el('copied').textContent = 'Secret copied. Paste only in GitHub Actions secrets.'
    } catch {
      const field = el('fallback')
      field.value = secret
      field.hidden = false
      field.focus()
      field.select()
      el('copied').textContent = 'Long press the field above, select all and copy privately.'
    }
  }
  el('copyPublic').onclick = async () => {
    try {
      await navigator.clipboard.writeText(fingerprint)
      el('publicStatus').textContent = 'Public fingerprint copied.'
    } catch { el('publicStatus').textContent = 'Select the 64 digits above to copy.' }
  }
}
if (typeof document !== 'undefined') setup()
