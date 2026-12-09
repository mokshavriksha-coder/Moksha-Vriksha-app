# Repository working rules

## Project shape
- Preserve the existing native Android application in `app/`.
- The browser/PWA lives in `web/`; do not replace or move Android sources.
- Keep business rules and payment trust boundaries consistent across clients. A UPI app's success callback is not proof of payment.
- Do not introduce recurring UPI mandates or automatic deductions. The ₹1 daily contribution remains voluntary and user-initiated.
- Never mark a donation as confirmed, or issue a confirmed receipt, without trusted verification.
- Keep donor details hidden by default and respect the admin-controlled visibility setting.
- Default language is North Karnataka Kannada; English is the secondary language.
- Use the exact Guruji name: ABHINAVA MURUGHENDRA SHIVACHARYA.
- Do not reintroduce the excluded English pamphlet or copy derived exclusively from it.
- Do not invent trust details, payment identifiers, credentials, operational claims, or privacy/security guarantees.

## Design system
Use the agreed orange/white palette consistently:
- Primary orange: #E87516
- Deep orange: #A94B08
- White: #FFFFFF
- Soft orange: #FFF4E8
- Warm border: #F3C69F
- Dark text: #231409
- Muted text: #6A482F
Status colors must remain semantically distinct (verified, pending, error).

## Change and automation policy
- Prefer small, reviewable changes on feature branches.
- Run relevant checks before proposing merge.
- CI may build/test and validate source; it must not publish releases, deploy production, alter secrets, or perform payment/admin actions.
- Do not auto-merge or auto-release.
- Ask for approval before changing payment flows, donor privacy, receipt rules, Firebase rules/schema, or production configuration.
- Never commit credentials, service-account files, keystores, signing secrets, or real donor data.
- When adding dependencies, explain why and use maintained, pinned versions where feasible.
