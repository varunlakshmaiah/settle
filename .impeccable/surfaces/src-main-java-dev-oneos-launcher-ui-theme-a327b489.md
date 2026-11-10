---
version: 1
slug: "src-main-java-dev-oneos-launcher-ui-theme-a327b489"
primary_target: "android/app/src/main/java/dev/oneos/launcher/ui/theme"
related_targets: []
---

# Daylight themes: Ticket and Plain

Scope: two additional themes for the OneOS launcher (`android/app/src/main/java/dev/oneos/launcher/ui/theme`), added to the existing five. Visitor mode: Operate.

Audience and job: the owner first, others later, reading the phone in bright daylight: a glance while walking or commuting, a second or two at arm's length on a mount while riding or driving, longer use sitting outside. The dark themes wash out there.

Constraints: a theme changes how things look, never what a screen contains or what a gesture does. No Material theming for colours or type. Contrast at least 4.5:1, targets at least 48 dp, no counts on the resting screen, state never by colour alone. Fonts bundled under a licence that allows it.

Chosen by the owner on 2026-11-11: Ticket wallet (a dealt challenger, judged competitive) and the category standard, to sit alongside stock Android.

## Direction contract

### Ticket

THESIS: The one item on the resting screen is a coupon whose state is stamped on it. Refuses the pale "accessibility theme": white stock is the daylight answer, and it still has a voice.

OWN-WORLD: White coupon stock, carrier navy for every word, rule and filled control, carbon purple for the clock's numerals only, one red for the stamp. Square corners, 1.5 dp navy rules, dashed perforations. Narrow grotesque for words, a struck typewriter face for the clock.

STORY: The user sees the time, sees at once whether someone is waiting because the coupon is stamped in red, and answers with one navy button.

FIRST VIEWPORT: A navy tab across the top with the weekday left and the date right. Under it a ruled box holding the clock at about 112 sp in carbon purple. Below, the coupon: perforation down its left edge, the stamp tilted at top right, the headline, the quoted message, then "Reply to Priya" filled navy with "Not this" outlined beside it. Along the bottom, four stubs divided by perforations name the swipes.

FORM: Jet-age airline ticket coupon, a dealt challenger chosen over the assigned direction. seed:613389a8e1b4b716. Signature move: the stamp, and the coupon tearing away sideways when "Not this" is tapped.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

### Plain

THESIS: The category standard, played straight: black on white in the phone's own typeface. Refuses nothing; convention is the commitment, at the craft level of stock Android.

OWN-WORLD: Pure white ground, black text, one Google blue for the action, a cool grey fill for containers, fully rounded buttons, 28 dp containers. The system sans throughout, heavier and larger than stock so it holds in sun.

STORY: The user reads the time and the one item without noticing a theme at all, and it matches the phone's other screens.

FIRST VIEWPORT: The date, then the clock on one line at about 112 sp bold, left-aligned. Below, the item: its label, the headline, the quoted message, a blue pill "Reply to Priya" and a plain "Not this". The gesture hint is one plain line of four labels at the bottom.

FORM: The standing exit, taken by the owner, alongside stock Android. seed:613389a8e1b4b716. Signature move: none by design.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance
