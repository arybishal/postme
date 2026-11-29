# PostMe Design System

This document defines the visual language, motion system, and screen layouts for the PostMe Android app. It is derived from the supplied three-screen reference: crisp white canvas, vibrant color-coded schedule cards (Amber, Periwinkle, Mint, Coral), coral-orange primary accents, soft pastel icon tiles, a 2x2 metadata detail layout, and a dark charcoal bottom navigation bar with an elevated circular center action.

## 1. Design direction

The interface feels bright, tactile, and effortlessly fluid — combining high-contrast editorial typography with playful, color-coded schedule cards and 120Hz spring-driven motion.

- **Canvas**: Pure crisp white (`#FFFFFF`) with subtle off-white (`#F5F6F8`) containers and tiles.
- **Color-coded schedule cards**: Upcoming posts and timeline items use vibrant, joyful card surfaces — Amber (`#F4C414`), Periwinkle (`#6C8AE4`), Mint (`#3CD070`), and Coral (`#F25C2A`) — with generous `24dp`–`28dp` corner radii and crisp white circular `↗` action buttons.
- **Primary accent**: Vibrant Coral-Orange (`#F25C2A`) marks active calendar days, primary CTA pills, active toggles, and active navigation icons.
- **Pastel icon tiles**: Soft Coral (`#FFF0EB`) rounded-square tiles with Coral-Orange icons anchor metadata grids and settings rows.
- **Dark bottom navigation**: A charcoal (`#1C1C1E`) bottom bar with icon + label tabs, a white circular active icon badge, and an elevated white circular center button (`Compose / AI`) nestled into the top edge.
- **120Hz Motion & Gestures**: Users can swipe horizontally between all 5 tabs (`HorizontalPager`) with spring physics, while every interactive element uses GPU-composited `graphicsLayer` press-scale and soft spring transitions.

## 2. Color tokens

| Token | Hex | Usage |
| --- | --- | --- |
| Canvas | `#FFFFFF` | Primary app background behind all screens |
| SurfaceSubtle | `#F5F6F8` | Input fields, circular header buttons, list tiles, unselected pills |
| SurfaceCard | `#FFFFFF` | Elevated white cards where needed |
| NavBarDark | `#1C1C1E` | Dark charcoal bottom navigation bar |
| Black | `#1A1A1E` | Primary text, dark ink, dark navigation chevrons |
| Muted | `#8E8E93` | Secondary text, captions, inactive nav icons/labels |
| Hairline | `#EFEFF2` | Subtle dividers and timeline rule lines |
| Coral | `#F25C2A` | Primary CTA buttons, selected calendar pill, active toggles, active nav icon |
| CoralSoft | `#FFF0EB` | Metadata icon tiles, soft accent badges, AI highlight pill |
| CoralBorder | `#F7A991` | Secondary outlined destructive/cancel button border |
| Amber | `#F4C414` | Schedule/event card variant 1 (paired with `#1A1A1E` ink) |
| Periwinkle | `#6C8AE4` | Schedule/event card variant 2 (paired with `#FFFFFF` ink) |
| Mint | `#3CD070` | Schedule/event card variant 3 (paired with `#FFFFFF` ink) |
| ElectricBlue | `#2575FC` | Highlighted platform / media link card in Post Details |
| ErrorRed | `#D93025` | Error status text and error dot |
| ErrorSoft | `#FDECEA` | Error status pill background |
| SuccessGreen | `#1E8E3E` | Published status text |
| SuccessSoft | `#E6F4EA` | Published status pill background |

Rules:
- Use `#1A1A1E` ink on Amber (`#F4C414`), White, and SurfaceSubtle (`#F5F6F8`).
- Use `#FFFFFF` ink on Coral (`#F25C2A`), Periwinkle (`#6C8AE4`), Mint (`#3CD070`), and ElectricBlue (`#2575FC`).
- Never use pure `#000000` for large surfaces; use `#1C1C1E` for the dark navigation bar and `#1A1A1E` for ink.

## 3. Typography

Geometric sans-serif with clear weight contrast and tight display tracking.

| Style | Size | Weight | Usage |
| --- | --- | --- | --- |
| Display | `32sp` | Bold | Hero counters, profile metrics |
| Headline | `22sp` | Bold | Screen titles ("PostMe Studio", "Post Schedule") |
| Title Large | `18sp` | Bold | Section titles, card headlines, detail hero title |
| Title Medium | `16sp` | SemiBold | Centered detail header, dialog titles |
| Title Small | `14sp` | SemiBold | Card titles, row titles, grid values |
| Body Large | `14sp` | Normal | Primary body copy |
| Body Medium | `13sp` | Normal | Post content, form values |
| Body Small | `12sp` | Normal | Descriptions, metadata, helper text |
| Label Large | `13sp` | SemiBold | Primary pill button labels |
| Label Medium | `11sp` | Medium | Compact rows, chips, nav labels |
| Label Small | `10sp` | Medium | Pills, counters, timeline timestamps |

## 4. Spacing and layout

- Screen horizontal padding: `18dp`.
- Card internal padding: `16dp`–`18dp` for feature/color cards, `14dp` for compact rows.
- Gap between cards: `12dp`.
- Gap between major sections: `18dp`.
- Bottom content clearance: `112dp` so the dark bottom bar and elevated center button never obscure scrollable content.
- Minimum touch target: `44dp` even for `36dp`–`40dp` circular buttons.

## 5. Shape and elevation

| Element | Radius |
| --- | --- |
| Feature / stacked color card | `26dp` |
| Timeline pill card | `22dp` |
| List row tile | `18dp` |
| Input field | `16dp` |
| Icon tile (2x2 grid / settings) | `12dp` |
| Button / Filter pill | `50%` (Full pill) |
| Calendar selected day pill | `14dp` |
| Bottom navigation bar | `28dp` top corners |
| Circular action button (`↗`, `<`, `>`) | `CircleShape` |

## 6. Motion & 120Hz Smoothness

- **High Refresh Rate**: `MainActivity` requests the highest supported display refresh rate (120Hz/90Hz) via `WindowManager.LayoutParams.preferredDisplayModeId` on supported devices.
- **Swipeable Tab Switching**: All 5 primary tabs live inside a `HorizontalPager` with `beyondViewportPageCount = 1` and spring-based `animateScrollToPage` synchronized with the bottom bar.
- **Spring Physics**: Interactive transitions use `spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)` for soft, organic deceleration without overshoot jitter.
- **GPU-Composited Feedback**: Buttons, cards, and nav items apply subtle `graphicsLayer { scaleX; scaleY }` press-scale (`0.96f`) and smooth `animateColorAsState` without triggering layout passes.
- **Layout Transitions**: Calendar strips, expandable sections, and filter counts use `animateContentSize` and `AnimatedContent` with fade + slide transitions.

## 7. Core components

### Screen header (Top Bar)
- **Tab screens**: Bold `Headline` title on the left, two `40dp` circular `SurfaceSubtle` (`#F5F6F8`) icon buttons on the right (with `8dp` gap).
- **Detail view**: `40dp` circular `SurfaceSubtle` back button (`<`) on the left, centered `Title Medium` title, `40dp` spacer on the right.

### Dark Bottom Navigation Bar
- Full-width `NavBarDark` (`#1C1C1E`) bar with `28dp` top corner radius and navigation bar insets.
- 5 items with icons + `10sp` labels: `Home`, `Schedule`, `Compose` (center), `Channels`, `Account`.
- **Active side tab**: `36dp` white circle behind a `Coral` (`#F25C2A`) icon, crisp white label below.
- **Inactive side tab**: `Muted` (`#8E8E93`) icon and label.
- **Center elevated button (`Compose`)**: `52dp` white circle offset upward (`-16dp`) with a `4dp` `NavBarDark` cutout ring, containing a dark `#1A1A1E` wand/compose icon, and label below.

### Stacked Colorful Schedule Cards (Home)
- Overlapping deck of up to 4 upcoming posts using `Amber`, `Periwinkle`, `Mint`, and `Coral` backgrounds (`26dp` radius, `-18dp` vertical overlap on subsequent cards).
- Each card displays the post title, clock icon + formatted time, and a `36dp` white circular `↗` button on the top-right.
- The front-most card displays overlapping platform badges + channel count at the bottom.
- Tapping any card opens the **Post Details** sheet.

### Post Details View (Middle Reference Screen)
- Header: `<` back button + centered "Post details".
- Title & full caption copy.
- **2x2 Metadata Grid**: 4 items (`Date`, `Status`, `Channels`, `Time`), each with a `38dp` `CoralSoft` (`#FFF0EB`) rounded-square icon tile (`Coral` icon), muted label, and bold value.
- **Highlighted Platform / Media Card**: `ElectricBlue` (`#2575FC`) `22dp` rounded card with platform/media title, status/ID, and a white inner pill displaying the media URI or channel summary with a copy button.
- **Target Channels List**: `SurfaceSubtle` (`#F5F6F8`) `18dp` rounded rows with circular platform badge, handle + platform name, and a white circular `↗` button.
- **Action Buttons**: Full-width `Coral` (`#F25C2A`) pill ("Publish now") and white pill with `CoralBorder` ("Cancel post" / "Delete").

## 8. Screen blueprints

1. **Home**: Header ("PostMe Studio" + Channels & Compose buttons), Workspace & Quick Stats strip, Stacked Colorful Schedule Deck ("Upcoming Posts" — tap to open Post Details), Recent Activity feed.
2. **Schedule (Queue)**: Header ("Post Schedule" + Today & CSV Import buttons), 7-day horizontal calendar strip with `Coral` selected day pill and post dots, Day subheader ("Weekday DD" + count summary + `<` light / `>` dark chevrons), Filter pills (`All`, `Scheduled`, `Published`, `Failed`), Timeline rows with `HH:mm` left timestamps + horizontal hairline + colorful pill cards with overlapping platform badges.
3. **Compose**: Header ("Compose"), Channel selector pills (`Coral` when selected), Content card (`SurfaceSubtle` fields, character counter, `CoralSoft` "Auto post" AI pill, "Hashtags", "AI image"), Media card, Schedule Date/Time rows with `CoralSoft` icon tiles, dual bottom pills (outlined "Post now" + `Coral` "Schedule").
4. **Channels**: Header ("Channels"), Connections summary card with `CoralSoft` badge, Provider cards with platform badge, handle, `Coral` toggle switch, Active/Paused pill, and circular Test / Delete / Edit buttons.
5. **Account (Settings)**: Header ("Account"), Identity card with `Coral` "PM" avatar + BYOK pill, Gemini AI key card with `Coral` save button, Public media host card, Battery optimization row with `CoralSoft` icon tile, App logs card, and App updates card.
