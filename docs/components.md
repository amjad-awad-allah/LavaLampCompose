# Ready-made components

Every component is filled with the same liquid as the lamp. [Back to the README](../README.md)

- [Loading Indicator](#loading-indicator)
- [Button](#button)
- [Card](#card)
- [Switch](#switch)
- [Slider](#slider)
- [Navigation Bar](#navigation-bar)
- [Split Choice](#split-choice)
- [Floating Menu](#floating-menu)
- [Logo](#logo)
- [PIN Field](#pin-field)
- [Pull to Refresh](#pull-to-refresh)
- [Screen Transition](#screen-transition)

## Loading Indicator

```kotlin
LavaLoadingIndicator()                          // Unknown duration
LavaLoadingIndicator(progress = { uploaded })   // From 0f to 1f
```

Without a progress, drops circle, melt together, and part. With one, liquid rises in a round glass.

- 48 dp by default and usable from 24 dp; change it with `Modifier.size()`.
- `colors` takes any list of colors, for example `listOf(scheme.primary, scheme.tertiary, scheme.secondary)`.
- Screen readers announce the loading state and the progress.
- `reducedMotion = true` calms the motion, and "Remove animations" in the system settings stops it.
- On API 30 and lower the drops overlap softly instead of melting together.

## Button

```kotlin
LavaButton(onClick = { save() }) { contentColor ->
    Text("Save", color = contentColor)
}
```

- The liquid gathers under the finger and swings back. Frames are only drawn while it moves.
- `LavaButtonDefaults.colors(palette)` adjusts any palette until black or white text on it reaches a contrast of 4.5. Use `LavaButtonColors` to set exact colors yourself.
- It is a regular button for touch, keyboard, and screen readers, at least 48 dp high.
- `reducedMotion = true` calms the motion, and "Remove animations" in the system settings stops it.

## Card

```kotlin
LavaCard(Modifier.fillMaxWidth()) { contentColor ->
    Text("Balance", color = contentColor)
}
```

- Slow liquid behind any content, clipped to `shape`. It does not react to touch or tilt.
- It takes its size from the content unless the modifier sets one.
- It stops while the card is scrolled off the screen or the app is in the background.
- At most 30 frames per second, on the same frames for all cards, and at `LavaQuality.MEDIUM` by default.
- `LavaCardDefaults.colors(palette)` keeps text readable, like that of the button.
- `reducedMotion = true` shows a still picture, and so does "Remove animations" in the system settings.

## Switch

```kotlin
LavaSwitch(checked = isOn, onCheckedChange = { isOn = it })
```

- A drop flows to the other side and takes on the colors of the lamp.
- The first of the `colors` is the drop, the second the track. `uncheckedColor` is for both while the switch is off.
- In a row that is clickable as a whole, use `Modifier.toggleable` on the row and pass `onCheckedChange = null`.

## Slider

```kotlin
LavaSlider(value = volume, onValueChange = { volume = it })
LavaSlider(value = stars, onValueChange = { stars = it }, valueRange = 1f..5f, steps = 3)
```

- The drop stays exactly under the finger, and the liquid behind it follows.
- `steps` counts the values between both ends, as in Material. `onValueChangeFinished` is called when the finger lifts.
- It works with the arrow keys, is mirrored in right-to-left layouts, and does not get in the way of vertical scrolling.
- Give it a name for screen readers with `Modifier.semantics { contentDescription = "Volume" }`.

## Navigation Bar

```kotlin
LavaNavigationBar(
    selectedIndex = tab,
    itemCount = tabs.size,
    onItemClick = { tab = it },
    contentPadding = WindowInsets.navigationBars.asPaddingValues()
) { index, contentColor ->
    Icon(tabs[index].icon, contentDescription = null, tint = contentColor)
    Text(tabs[index].name, color = contentColor)
}
```

- A drop flows to the selected item. Works best with three to five.
- `LavaNavigationBarDefaults.colors(palette, container)` keeps all items readable. Pass the surface color of your theme as the `container`.

The switch, the slider, and the navigation bar only draw frames while the liquid moves. `reducedMotion = true` keeps the drop from stretching and swinging, "Remove animations" in the system settings makes it change places at once, and on API 30 and lower it has a plain edge.

## Split Choice

For a choice that must not happen by accident, such as answering or declining a call.

```kotlin
var choice by remember { mutableStateOf<LavaSplitSide?>(null) }

LavaSplitChoice(
    choice = choice,
    onChoose = { choice = it },
    modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(36.dp)),
    start = { contentColor -> Text("Answer", color = contentColor) },
    end = { contentColor -> Text("Decline", color = contentColor) }
)
```

- Two liquids touch along a flowing border and exchange drops all the time. Dragging from one side towards the other pulls a drop into the other liquid, which flows back past it. Once it is far enough in, both liquids mix, and the chosen one floods the rest.
- Letting go earlier pulls the drop back, and a tap only moves the liquid.
- The border leans by `slant`. `surfaceDip = 0.2f` gives the liquids a surface at the top that slopes down to where they meet, for the lower part of a screen.
- Set `choice` back to `null` to ask again.
- `LavaSplitChoiceDefaults.colors(start, end)` keeps the content readable on any two palettes.
- Both sides are buttons for keyboards and screen readers, which need no dragging.
- `reducedMotion = true` calms the liquid. With "Remove animations" in the system settings it stands still, but still follows the finger.
- It is a component for your own screens. Only the default phone app can replace the system's call screen.

## Floating Menu

```kotlin
var isOpen by remember { mutableStateOf(false) }

LavaFloatingMenu(
    isExpanded = isOpen,
    onExpandedChange = { isOpen = it },
    itemCount = actions.size,
    onItemClick = { index -> actions[index].run() },
    modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
    item = { index, contentColor -> Icon(actions[index].icon, actions[index].name, tint = contentColor) }
) { contentColor ->
    Icon(Icons.Default.Add, "More actions", tint = contentColor)
}
```

- The drops leave the button one after the other, and flow back into it. Works best with two to five.
- It always takes the space of the open menu, but touches between the drops reach what is behind it.
- The button, an action, and the Escape key close it. For the back gesture, add a `BackHandler(enabled = isOpen)`.
- It takes its colors from `LavaButtonDefaults.colors(palette)`, which keeps the icons readable.
- `reducedMotion = true` keeps the drops from stretching and swinging, and "Remove animations" in the system settings shows them at once.

## Logo

```kotlin
var isFormed by remember { mutableStateOf(false) }

LavaLogo(
    painter = painterResource(R.drawable.logo),
    contentDescription = "Acme",
    isFormed = isFormed,
    modifier = Modifier.size(200.dp)
)
```

- Blobs drift about, gather to form the picture while `isFormed` is true, and melt again.
- Only the transparency of the picture counts, so use a vector or an image without a background. The finished shape has its exact outline, filled with flowing `colors`.
- A new `painter` lets the blobs melt first and then gather in the new shape.
- `blobCount` goes up to 40. More blobs follow fine shapes better on the way.
- `reducedMotion = true` calms the blobs and lets the finished shape stand still. With "Remove animations" in the system settings it appears at once.

## PIN Field

```kotlin
LavaPinField(value = pin, onValueChange = { pin = it }, isError = isWrong)
LavaPinField(value = code, onValueChange = { code = it }, length = 6, showDigits = true)
```

- A drop falls and splashes with each digit. A complete code melts together, and a wrong one falls apart and shakes.
- It is a real text field: it opens the number keyboard, takes pasted codes, and accepts digits of any language. `onValueChange` only gets the digits 0 to 9.
- For a screen with its own number keys, set `readOnly = true` and change `value` yourself.
- Screen readers treat it as a password unless `showDigits` is set. Name it with `Modifier.semantics { contentDescription = "PIN" }`.
- `reducedMotion = true` lets the drops grow in place without falling or shaking, and "Remove animations" in the system settings shows them at once.

## Pull to Refresh

```kotlin
LavaPullToRefresh(isRefreshing = isLoading, onRefresh = { reload() }) {
    LazyColumn(Modifier.fillMaxSize()) { /* … */ }
}
```

- A drop stretches from the top edge and comes off once the pull is long enough. Letting go then calls `onRefresh`, once for each pull.
- While `isRefreshing` is true, the drop splits into droplets that circle. Screen readers announce it as loading.
- The user can push the droplets away and keep scrolling.
- Pulling needs a pointer, so offer a button or menu item for refreshing as well.
- `reducedMotion = true` calms the droplets and keeps the list from bouncing.

## Screen Transition

```kotlin
LavaTransition(targetState = screen) { current ->
    when (current) {
        Screen.HOME -> HomeScreen()
        Screen.DETAILS -> DetailsScreen()
    }
}
```

- Liquid rises over the old screen and uncovers the new one. Use `direction = LavaTransitionDirection.DOWN` on the way back.
- Only one screen is composed at a time. They are exchanged while the liquid hides them.
- Going back in the middle of a transition turns the liquid around without a jump.
- State kept with `remember` is lost when a screen leaves, as in any `when`. Hoist it, or use a `SaveableStateHolder`.
- 900 ms by default. `reducedMotion = true` fades between the screens instead, and "Remove animations" in the system settings changes them at once.
