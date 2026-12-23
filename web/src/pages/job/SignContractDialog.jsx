import { useEffect, useState } from 'react'
import { contractsApi } from '../../api/client.js'
import { SIGN_METHOD_LABEL, pinError, signPayload, validateSigner } from '../../data/contracts.js'

const STEP_MS = 1500 // 模擬讀卡每一步的時間
const CARD_STEPS = [['DETECT', '偵測讀卡機'], ['READ', '讀取憑證'], ['PIN', '輸入 PIN 碼'], ['DONE', '簽章完成']]

/** 示意 QR Code：固定的方格圖案，不含任何網址或資料 */
function FakeQrCode() {
  const size = 21
  const finder = (x, y) => [[0, 0], [size - 7, 0], [0, size - 7]].map(([fx, fy]) => {
    const dx = x - fx, dy = y - fy
    if (dx < -1 || dx > 7 || dy < -1 || dy > 7) return null
    const ring = Math.max(Math.abs(dx - 3), Math.abs(dy - 3))
    return ring === 3 || ring <= 1
  }).find((v) => v !== null)
  const cells = []
  for (let y = 0; y < size; y++) {
    for (let x = 0; x < size; x++) {
      if (finder(x, y) ?? (x * 7 + y * 13 + x * y * 3) % 5 < 2) cells.push(<rect key={`${x}-${y}`} x={x} y={y} width="1" height="1" />)
    }
  }
  return (
    <svg className="fake-qr" viewBox={`-1 -1 ${size + 2} ${size + 2}`} role="img" aria-label="示意 QR Code，沒有實際作用" shapeRendering="crispEdges">
      {cells}
    </svg>
  )
}

/** 模擬自然人憑證簽署：填資料與選方式 → 實體卡或手機掃碼 → 完成（openspec: add-contract-signing） */
export default function SignContractDialog({ contractId, onClose, onSigned, onFailed }) {
  const [step, setStep] = useState('FORM') // FORM → DETECT → READ → PIN → DONE，或 FORM → QR → DONE
  const [form, setForm] = useState({ signerName: '', idLast4: '' })
  const [method, setMethod] = useState('CARD')
  const [pin, setPin] = useState('')
  const [errors, setErrors] = useState({})
  const [busy, setBusy] = useState(false)
  const [mine, setMine] = useState(null) // 簽署完成後我的簽章

  useEffect(() => {
    const next = { DETECT: 'READ', READ: 'PIN' }[step]
    if (!next) return
    const timer = setTimeout(() => setStep(next), STEP_MS)
    return () => clearTimeout(timer)
  }, [step])

  useEffect(() => {
    const onKey = (e) => { if (e.key === 'Escape' && !busy) onClose() }
    window.addEventListener('keydown', onKey)
    return () => window.removeEventListener('keydown', onKey)
  }, [busy, onClose])

  /** 修改欄位時清掉該欄的錯誤訊息 */
  const edit = (field) => (e) => {
    setForm({ ...form, [field]: e.target.value })
    setErrors({ ...errors, [field]: undefined })
  }

  function start(e) {
    e.preventDefault()
    const found = validateSigner(form)
    setErrors(found)
    if (!Object.keys(found).length) setStep(method === 'CARD' ? 'DETECT' : 'QR')
  }

  function back() {
    setPin('')
    setErrors({})
    setStep('FORM')
  }

  async function sign() {
    setBusy(true)
    setErrors({})
    try {
      const contract = await contractsApi.sign(contractId, signPayload(form, method))
      setMine(onSigned(contract))
      setStep('DONE')
    } catch (err) {
      setErrors({ form: err.errors?.[0]?.message ?? err.message })
      onFailed()
    } finally {
      setPin('')
      setBusy(false)
    }
  }

  function submitPin(e) {
    e.preventDefault()
    const message = pinError(pin)
    if (message) setErrors({ pin: message })
    else sign()
  }

  const stepIndex = CARD_STEPS.findIndex(([key]) => key === step)
  return (
    <div className="modal-backdrop">
      <div className="modal card sign-dialog" role="dialog" aria-modal="true" aria-labelledby="sign-title">
        <h3 id="sign-title">自然人憑證簽署 <span className="sim-tag">模擬</span></h3>
        {method === 'CARD' && step !== 'FORM' && (
          <ol className="sign-steps">
            {CARD_STEPS.map(([key, label], i) => (
              <li key={key} className={i < stepIndex || step === 'DONE' ? 'done' : i === stepIndex ? 'now' : ''}
                aria-current={i === stepIndex ? 'step' : undefined}>{label}</li>
            ))}
          </ol>
        )}

        {step === 'FORM' && (
          <form onSubmit={start} noValidate>
            <p className="muted small">專題展示用，不會連接內政部憑證管理中心，也沒有法律效力。</p>
            <label>真實姓名
              <input value={form.signerName} maxLength={30} autoFocus autoComplete="off"
                onChange={edit('signerName')} />
              {errors.signerName && <small className="form-error">{errors.signerName}</small>}
            </label>
            <label>身分證末四碼
              <input value={form.idLast4} maxLength={4} inputMode="numeric" autoComplete="off"
                onChange={edit('idLast4')} />
              {errors.idLast4 && <small className="form-error">{errors.idLast4}</small>}
            </label>
            <fieldset className="sign-methods">
              <legend>簽署方式</legend>
              {[['CARD', '插卡並輸入 PIN 碼'], ['MOBILE', '用手機掃描 QR Code']].map(([key, hint]) => (
                <label key={key} className={method === key ? 'picked' : ''}>
                  <input type="radio" name="sign-method" checked={method === key} onChange={() => setMethod(key)} />
                  <span><b>{SIGN_METHOD_LABEL[key]}</b><small className="muted">{hint}</small></span>
                </label>
              ))}
            </fieldset>
            <div className="row">
              <button className="btn primary">下一步</button>
              <button type="button" className="btn ghost" onClick={onClose}>取消</button>
            </div>
          </form>
        )}

        {(step === 'DETECT' || step === 'READ') && (
          <div className="sign-wait" role="status">
            <span className="spinner" aria-hidden="true" />
            {step === 'DETECT' ? '正在偵測讀卡機…' : '已插入卡片，正在讀取憑證…'}
          </div>
        )}

        {step === 'PIN' && (
          <form onSubmit={submitPin} noValidate>
            <p className="sim-warning">請隨意輸入 6–8 位數字，<b>不要輸入真實的 PIN 碼</b>。PIN 碼只在瀏覽器檢查格式，不會送出或保存。</p>
            <label>模擬 PIN 碼
              <input type="password" value={pin} maxLength={8} inputMode="numeric" autoComplete="off" autoFocus
                onChange={(e) => { setErrors({}); setPin(e.target.value) }} />
              {errors.pin && <small className="form-error">{errors.pin}</small>}
            </label>
            <div className="row"><button className="btn primary" disabled={busy}>{busy ? '簽章中…' : '確認簽署'}</button></div>
          </form>
        )}

        {step === 'QR' && (
          <div className="sign-qr">
            <FakeQrCode />
            <p className="muted small">QR Code 只是示意圖，掃描沒有實際作用。按下按鈕代表手機已完成驗證。</p>
            <button type="button" className="btn primary" disabled={busy} onClick={sign}>{busy ? '簽章中…' : '模擬手機已掃碼'}</button>
          </div>
        )}

        {step === 'DONE' && (
          <div role="status">
            <p className="ok-text"><b>✓ 簽章完成</b></p>
            <p className="small">簽署方式：{SIGN_METHOD_LABEL[mine?.signMethod]}<br />憑證序號：<code>{mine?.certificateSerial}</code></p>
            <button type="button" className="btn primary" autoFocus onClick={onClose}>完成</button>
          </div>
        )}

        {errors.form && <p className="form-error">{errors.form}</p>}
        {step !== 'FORM' && step !== 'DONE' && (
          <button type="button" className="linklike small sign-back" disabled={busy} onClick={back}>← 返回重選簽署方式</button>
        )}
      </div>
    </div>
  )
}
