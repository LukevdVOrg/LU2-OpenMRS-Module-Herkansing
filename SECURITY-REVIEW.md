# Security review: Appointment Scheduling

## Scope and method

Read-only source review of the Appointment Scheduling module's `api` and
`omod` code. No live systems, payloads, or dynamic penetration tests were used.

## Findings

### HIGH — Stored cross-site scripting in appointment-block deletion dialog

- **Location:** `omod/src/main/webapp/appointmentBlockList.jsp:248-264`
- **Confidence:** 9/10
- **Evidence:** The dialog reads the stored appointment `reason` at line 248,
  concatenates it into an HTML string at line 260, then assigns the string to
  `deleteDialogTable.innerHTML` at line 264. The reason is therefore interpreted
  as markup rather than displayed strictly as text.
- **Precondition and impact:** An authenticated user able to create or edit an
  appointment can store markup in its reason. When another user opens the
  relevant appointment-block deletion dialog, that markup may execute in that
  user's browser with the application's origin.
- **Recommendation:** Construct the table using DOM APIs and assign untrusted
  values with `textContent` (or an equivalent text-safe API). Review other
  dynamic values interpolated into HTML in the same dialog.

## Validation limitations

This is a source-level finding, not a dynamically reproduced exploit. No
payloads were run and no live or external systems were tested. XSS-specific
automated test coverage was not established.
