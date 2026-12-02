# Dispatch 2026-12-02 D-1: the iOS designer's first job: where the iOS app follows iPhone habits and where it matches Android, and the order of the screens

For the iOS designer (its first session). Governing rules: this repository's `CLAUDE.md` and through it Forager's
(`pre-main`), including its rule on the Restricted Object. Record: RECORD -243, with -12 and -13 (the role).

## The owner's words
On the role, 2026-10-28: "Add an iOS designer (Recommended)" ("Its own role in Forager-iOS, proposing its own name like the
others"); "Yes on the designer role"; "After Phase 1 is fine". On 2026-12-02, asked the order of the screens after the map:
**"Ask the designer first"**. Also: "Keep porting the app in progress, we should get this done as soon as possible for an
iOS release. Device check will have to be ran by simulator". Bundle identifier: "com.zynergylabs.forager.app".

## Read first
Forager's `docs/process/designer-profile.md` on `pre-main` (Sage Wayfinder's role: it proposes and shows, the owner rules,
a coder builds; it does not edit code). Take its working rules; you are a separate role, not Sage. Then:
`docs/plans/2026-11-12-app-port-plan.md` (phases, the dependency table, the owner's open decisions);
`docs/research/2026-11-28-port-map/` (`SUMMARY.md`'s 15 owner questions; `ui-availability-log.md`, `ui-map-rest.md`);
Forager's app as it is on `pre-main` (its screens and tabs, read from code; Forager's `docs/plans/understory-design-system.md`
and `CLAUDE.md`'s design principles, which quote the owner).

## The job: a proposal, not code
`docs/design/2026-12-02-ios-habits-and-screen-order.md` on a new branch `design-d1` from `main`:
1. **Your name:** propose three, each with a line of why, as the other roles did. The owner chooses.
2. **Where iOS follows iPhone habits and where it matches Android**, surface by surface (navigation and Back, tabs, sheets
   and dialogs, toasts, permission prompts, the map's controls, type and font, Material Expressive or iPhone conventions):
   for each, two or three options with a recommendation, described as behaviour a person sees, from prior art (Apple's
   Human Interface Guidelines, comparable outdoor and map apps on iPhone), with sources. Fold in the port map's owner
   questions 7 to 10 and 12 to 14 where they belong.
3. **The order of the screens after the map**, for a first release as soon as possible: what a first release needs at
   minimum (with the safety features the owner has ruled on in Forager's record, such as the sundown alerts and the way
   back), and an order with a recommendation and the reason. Say what each screen depends on in shared code.
4. **What only a phone can show**, which the simulator cannot (location in the background, notifications, sensors), so the
   owner can see what "device check by simulator" leaves unchecked for a release.
Write questions for the owner in the form the other roles use: each with two or three options and a recommendation.

## Rules
Branch `design-d1` only; no PR, no merge, no force push; no code, build or workflow file; no `RECORD.md`. Commits end with
exactly `Co-Authored-By: Claude <noreply@anthropic.com>`, author slayer8366 with the no-reply address. No coordinates.
Every claim about the app with file and line, every claim about iOS conventions with a source, or marked unverified.
