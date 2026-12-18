# PERSONALIZATION SHEET & CLOCK TEST PLAN

This plan validates that fine-tuning controls are securely contained in the Bottom Sheet and fully synchronized with the core engines.

## 1. Trigger & Modal Dismissal
- **Step 1**: Click the "Personalizar" icon/button on the header.
- **Step 2**: Verify the `ModalBottomSheet` slides up smoothly.
- **Step 3**: Click outside or click the Close (X) icon; verify the sheet closes without state loss.

## 2. Humanized Duration Selector
- **Step 1**: Inside the sheet, view the horizontal duration options: `5m`, `15m`, `30m`, `1h`, `Sem pressa`.
- **Step 2**: Tap `"1 hora"`.
- **Step 3**: Verify that the main UI reflects this update instantly on the recommended plan's duration pill.

## 3. Analog Clock Selector Dialog
- **Step 1**: Tap the "Horário da Sessão" row inside the bottom sheet.
- **Step 2**: Verify the custom `ClockDialog` appears with the analog clock face.
- **Step 3**: Select hour `8` and tap `"Noite / Madrugada"` (PM mode). Verify the digital readout displays `20:00`.
- **Step 4**: Tap **[ Confirmar ]**.
- **Step 5**: Verify the session hour is successfully saved and mapped as 20h.
