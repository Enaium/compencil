/*
 * Copyright (c) 2026 Enaium
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package cn.enaium.compencil.samples.fluent

import cn.enaium.compencil.fluent2.Avatar
import cn.enaium.compencil.fluent2.Badge
import cn.enaium.compencil.fluent2.Button
import cn.enaium.compencil.fluent2.Card
import cn.enaium.compencil.fluent2.Checkbox
import cn.enaium.compencil.fluent2.CompoundButton
import cn.enaium.compencil.fluent2.CounterBadge
import cn.enaium.compencil.fluent2.Dialog
import cn.enaium.compencil.fluent2.DialogActions
import cn.enaium.compencil.fluent2.DialogBody
import cn.enaium.compencil.fluent2.DialogContent
import cn.enaium.compencil.fluent2.DialogSurface
import cn.enaium.compencil.fluent2.DialogTitle
import cn.enaium.compencil.fluent2.Divider
import cn.enaium.compencil.fluent2.FluentButtonAppearance
import cn.enaium.compencil.fluent2.FluentDensity
import cn.enaium.compencil.fluent2.FluentMessageBarIntent
import cn.enaium.compencil.fluent2.FluentTheme
import cn.enaium.compencil.fluent2.IconButton
import cn.enaium.compencil.fluent2.Menu
import cn.enaium.compencil.fluent2.MenuDivider
import cn.enaium.compencil.fluent2.MenuItem
import cn.enaium.compencil.fluent2.MenuList
import cn.enaium.compencil.fluent2.MenuPopover
import cn.enaium.compencil.fluent2.MessageBar
import cn.enaium.compencil.fluent2.Persona
import cn.enaium.compencil.fluent2.ProgressBar
import cn.enaium.compencil.fluent2.RadioButton
import cn.enaium.compencil.fluent2.SearchBox
import cn.enaium.compencil.fluent2.Slider
import cn.enaium.compencil.fluent2.Spinner
import cn.enaium.compencil.fluent2.SplitButton
import cn.enaium.compencil.fluent2.Switch
import cn.enaium.compencil.fluent2.TextField
import cn.enaium.compencil.fluent2.ToggleButton
import cn.enaium.compencil.foundation.FlowRow
import cn.enaium.compencil.foundation.Icons
import cn.enaium.compencil.geometry.Alignment
import cn.enaium.compencil.geometry.Rect
import cn.enaium.compencil.geometry.dp
import cn.enaium.compencil.graphics.ImageBitmap
import cn.enaium.compencil.runtime.Composable
import cn.enaium.compencil.runtime.mutableStateOf
import cn.enaium.compencil.runtime.remember
import cn.enaium.compencil.runtime.rememberSaveable
import cn.enaium.compencil.ui.HorizontalArrangement
import cn.enaium.compencil.ui.Modifier
import cn.enaium.compencil.ui.Row
import cn.enaium.compencil.ui.SemanticsRole
import cn.enaium.compencil.ui.Text
import cn.enaium.compencil.ui.VerticalArrangement
import cn.enaium.compencil.ui.boundsInRoot
import cn.enaium.compencil.ui.fillMaxWidth
import cn.enaium.compencil.ui.onPlaced
import cn.enaium.compencil.ui.padding
import cn.enaium.compencil.ui.semantics
import kotlin.math.abs
import kotlin.math.roundToInt

internal enum class FluentCategory { Actions, Inputs, Surfaces, Display, Feedback, Layout }

internal class FluentApi(val name: String, val guidance: String)

internal enum class FluentFamily(
    val title: String,
    val category: FluentCategory,
    val summary: String,
    val apis: List<FluentApi>,
    val example: @Composable () -> Unit,
) {
    Buttons(
        "Buttons", FluentCategory.Actions,
        "Compare five button appearances at comfortable and compact densities.",
        listOf(
            FluentApi("Button", "Run a single action. Choose the primary appearance for the main action on a surface."),
            FluentApi("FluentButtonAppearance", "Choose a primary, secondary, outline, subtle, or transparent button."),
            FluentApi("FluentDensity", "Choose comfortable or compact sizing for controls that support density."),
            FluentApi("FluentTheme", "Provide a color scheme, typography, spacing, radii, and density to a subtree."),
        ),
        { FluentButtonsExample() },
    ),
    CompoundButtons(
        "Compound buttons", FluentCategory.Actions,
        "Pair a command with a short description of what it creates.",
        listOf(
            FluentApi("CompoundButton", "Pair a command label with a second line that explains its result."),
        ),
        { FluentCompoundButtonsExample() },
    ),
    SplitButtons(
        "Split buttons", FluentCategory.Actions,
        "Export in the current format or open the adjacent format chooser.",
        listOf(
            FluentApi("SplitButton", "Run the main command or open the adjacent menu to choose a format."),
        ),
        { FluentSplitButtonExample() },
    ),
    ToggleButtons(
        "Toggle buttons", FluentCategory.Actions,
        "Pin a document to keep it at the top of a collection.",
        listOf(
            FluentApi("ToggleButton", "Bind checked to a Boolean to keep a command selected between presses."),
        ),
        { FluentToggleButtonsExample() },
    ),
    IconButtons(
        "Icon buttons", FluentCategory.Actions,
        "Use a compact icon action to add a task to a list.",
        listOf(
            FluentApi("IconButton", "Give an icon-only command an accessible name that describes the action."),
        ),
        { FluentIconButtonsExample() },
    ),
    Checkboxes(
        "Checkboxes", FluentCategory.Inputs,
        "Choose which materials to include in a project handoff.",
        listOf(
            FluentApi("Checkbox", "Use an independent checked value for each option in a multi-selection group."),
        ),
        { FluentCheckboxesExample() },
    ),
    RadioButtons(
        "Radio buttons", FluentCategory.Inputs,
        "Select one delivery schedule for an activity digest.",
        listOf(
            FluentApi("RadioButton", "Derive the selected state of each option from a single shared choice."),
        ),
        { FluentRadioButtonsExample() },
    ),
    Switches(
        "Switches", FluentCategory.Inputs,
        "Turn automatic backup on or off for a notebook.",
        listOf(
            FluentApi("Switch", "Apply a Boolean setting immediately when its value changes."),
        ),
        { FluentSwitchesExample() },
    ),
    Sliders(
        "Sliders", FluentCategory.Inputs,
        "Set playback volume by dragging the thumb or stepping through the range.",
        listOf(
            FluentApi("Slider", "Update a numeric value within valueRange as the thumb moves."),
        ),
        { FluentSlidersExample() },
    ),
    TextFields(
        "Text fields", FluentCategory.Inputs,
        "Edit a project title and a multiline note with inline feedback for an empty title.",
        listOf(
            FluentApi("TextField", "Keep the input value in state. Use a label and a specific validation message for invalid input."),
        ),
        { FluentTextFieldsExample() },
    ),
    SearchBoxes(
        "Search boxes", FluentCategory.Inputs,
        "Filter a project folder list as you type.",
        listOf(
            FluentApi("SearchBox", "Filter results from the edited value and provide feedback when no items match."),
        ),
        { FluentSearchBoxesExample() },
    ),
    Menus(
        "Menus", FluentCategory.Actions,
        "Open a filter menu from an action and choose an item from its popover.",
        listOf(
            FluentApi("Menu", "Open a menu at the trigger bounds and dismiss it from the scrim or Escape."),
            FluentApi("MenuPopover", "Render the elevated menu surface."),
            FluentApi("MenuList", "Lay out menu rows with the Fluent 4dp inset and 128dp minimum width."),
            FluentApi("MenuItem", "Run one action with a 32dp row, 6dp inset and hover state."),
            FluentApi("MenuDivider", "Separate groups inside a menu list."),
        ),
        { FluentMenusExample() },
    ),
    Cards(
        "Cards", FluentCategory.Surfaces,
        "Keep a project summary and its expandable details together on one surface.",
        listOf(
            FluentApi("Card", "Group one subject and its related actions in a single surface."),
        ),
        { FluentCardsExample() },
    ),
    Dialogs(
        "Dialogs", FluentCategory.Surfaces,
        "Confirm a destructive workspace action in a centered modal dialog.",
        listOf(
            FluentApi("Dialog", "Show a modal scrim and place the dialog surface in the center."),
            FluentApi("DialogSurface", "Use the 8dp-rounded, 600dp-capped Fluent dialog surface."),
            FluentApi("DialogBody", "Add the 24dp content inset and 8dp vertical gap."),
            FluentApi("DialogTitle", "Use the 20sp semibold dialog title."),
            FluentApi("DialogContent", "Explain the result before the actions."),
            FluentApi("DialogActions", "Right-align the action buttons with an 8dp gap."),
        ),
        { FluentDialogsExample() },
    ),
    AvatarsAndPersonas(
        "Avatars and personas", FluentCategory.Display,
        "Represent a person with initials, an image, or a name and role.",
        listOf(
            FluentApi("Avatar", "Represent a person with their image or initials derived from their name."),
            FluentApi("Persona", "Pair an avatar and a display name with optional secondary text."),
        ),
        { FluentPeopleExample() },
    ),
    Badges(
        "Badges", FluentCategory.Feedback,
        "Mark an unread update with a dot and show an inbox total with a capped count.",
        listOf(
            FluentApi("Badge", "Mark a status or activity and provide its meaning in surrounding text."),
            FluentApi("CounterBadge", "Show a numeric count, capping the visible value with max."),
        ),
        { FluentBadgesExample() },
    ),
    MessageBars(
        "Message bars", FluentCategory.Feedback,
        "Preview informational, success, warning, and error messages for a shared document.",
        listOf(
            FluentApi("MessageBar", "Communicate the status of a surface, with a title and a short message."),
            FluentApi("FluentMessageBarIntent", "Choose Info, Success, Warning, or Error to match a message's purpose."),
        ),
        { FluentMessageBarsExample() },
    ),
    ProgressIndicators(
        "Progress indicators", FluentCategory.Feedback,
        "Track a file transfer and show pending work while a connection is being established.",
        listOf(
            FluentApi("ProgressBar", "Provide a fraction for known progress or use the indeterminate state while the total is unknown."),
            FluentApi("Spinner", "Show ongoing work when its duration is unknown. Pair it with a meaningful status label."),
        ),
        { FluentProgressExample() },
    ),
    Dividers(
        "Dividers", FluentCategory.Layout,
        "Separate two agenda items with a horizontal rule and adjust its emphasis.",
        listOf(
            FluentApi("Divider", "Visually separate related groups without adding another container."),
        ),
        { FluentDividersExample() },
    ),
    Textareas(
        "Textareas", FluentCategory.Inputs,
        "Edit multiline notes with labels, tags, field hints and inline information.",
        listOf(
            FluentApi("Textarea", "Edit multiline text with a 1dp Fluent outline and optional validation message."),
            FluentApi("Label", "Pair a control with a 14sp semibold label and optional required marker."),
            FluentApi("InfoLabel", "Expose a short explanatory hint next to a label."),
            FluentApi("InteractionTag", "Represent an applied filter with an optional dismiss action."),
            FluentApi("MessageBarGroup", "Stack related status messages with an 8dp gap."),
        ),
        { FluentTextareaExample() },
    ),
    Lists(
        "Lists", FluentCategory.Display,
        "Present selectable project rows with primary and secondary text.",
        listOf(
            FluentApi("List", "Lay out related Fluent list rows with a 2dp gap."),
            FluentApi("ListItem", "Render a 44dp row with selection, hover and optional leading/trailing slots."),
        ),
        { FluentListExample() },
    ),
    Alerts(
        "Alerts", FluentCategory.Feedback,
        "Compare informational, success, warning and error alert surfaces.",
        listOf(
            FluentApi("Alert", "Show an inline intent surface with a title and optional action."),
            FluentApi("FluentAlertIntent", "Choose Info, Success, Warning or Error."),
        ),
        { FluentAlertExample() },
    ),
    Carousels(
        "Carousels", FluentCategory.Display,
        "Browse featured projects in a horizontal Fluent carousel.",
        listOf(
            FluentApi("Carousel", "Page through horizontally arranged content with navigation dots."),
        ),
        { FluentCarouselExample() },
    ),
    MenuOptions(
        "Menu options", FluentCategory.Actions,
        "Toggle a setting and choose one option from a checkable menu.",
        listOf(
            FluentApi("MenuButton", "Open a Fluent menu at the bounds of a custom trigger."),
            FluentApi("MenuItemCheckbox", "Toggle a boolean with a leading check indicator."),
            FluentApi("MenuItemRadio", "Choose one option within a group."),
            FluentApi("MenuGroup", "Label a group of related menu rows."),
            FluentApi("MenuItemWithDescription", "Pair a menu command with supporting text."),
        ),
        { FluentMenuOptionsExample() },
    ),
    CardSections(
        "Card sections", FluentCategory.Surfaces,
        "Compose a card from header, preview, body and footer sections.",
        listOf(
            FluentApi("CardHeader", "Place a title, description and action at the top of a card."),
            FluentApi("CardPreview", "Reserve the media or preview area of a card."),
            FluentApi("CardFooter", "Place card actions in a consistent footer."),
        ),
        { FluentCardLayoutExample() },
    ),
    FieldSelection(
        "Field and selection", FluentCategory.Inputs,
        "Compose labelled fields, radio groups, steppers, ratings and color swatches.",
        listOf(
            FluentApi("Field", "Pair a label, hint and validation state with a control."),
            FluentApi("RadioGroup", "Coordinate a set of Radio options under one value."),
            FluentApi("SpinButton", "Step a bounded numeric value with up/down controls."),
            FluentApi("Rating", "Collect a star rating from one to max."),
            FluentApi("SwatchPicker", "Choose a color from a row of accessible swatches."),
            FluentApi("FluentValidationState", "Choose None, Error, Warning or Success for field validation."),
        ),
        { FluentFieldSelectionExample() },
    ),
    DropdownsAndTags(
        "Dropdowns and tags", FluentCategory.Inputs,
        "Select options, filter a combobox and collect dismissible tags.",
        listOf(
            FluentApi("Dropdown", "Select one or more options from an anchored popup."),
            FluentApi("Combobox", "Edit a value while filtering a popup option list."),
            FluentApi("Tag", "Represent an applied value with an optional dismiss action."),
            FluentApi("TagGroup", "Wrap related tags with 4dp gaps."),
            FluentApi("AvatarGroup", "Overlap avatars and summarize the remainder."),
            FluentApi("Skeleton", "Place animated neutral placeholders while content loads."),
            FluentApi("SkeletonItem", "Render one circle, rectangle or line placeholder."),
            FluentApi("SkeletonShape", "Choose Rectangle, Circle or Line."),
            FluentApi("SkeletonAnimation", "Choose Wave, Pulse or None."),
            FluentApi("Link", "Run a brand-colored inline action."),
            FluentApi("Option", "Render a 32dp row inside dropdown and picker surfaces."),
        ),
        { FluentDropdownsAndTagsExample() },
    ),
    NavigationAndDisclosure(
        "Navigation and disclosure", FluentCategory.Layout,
        "Disclose content, orient the user and browse destinations.",
        listOf(
            FluentApi("Accordion", "Expand and collapse related sections in place."),
            FluentApi("Breadcrumb", "Show the current location within a hierarchy."),
            FluentApi("TabList", "Switch between peer views with a brand indicator."),
            FluentApi("Toolbar", "Group compact actions with 4dp gaps."),
            FluentApi("InlineDrawer", "Keep navigation visible beside the page content."),
            FluentApi("Nav", "Lay out navigation destinations in a pane."),
            FluentApi("NavItem", "Select one destination in a navigation pane."),
            FluentApi("NavCategory", "Disclose a nested group of destinations."),
            FluentApi("AccordionHeader", "Toggle an accordion section from a 44dp header."),
            FluentApi("AccordionItem", "Place a header and panel inside an accordion item."),
            FluentApi("AccordionPanel", "Reveal related content below an accordion header."),
            FluentApi("BreadcrumbItem", "Group one breadcrumb link and its divider."),
            FluentApi("BreadcrumbButton", "Render a breadcrumb destination or the current item."),
            FluentApi("BreadcrumbDivider", "Separate two breadcrumb destinations with a chevron."),
            FluentApi("Tab", "Switch one view with a 2dp selected indicator."),
            FluentApi("ToolbarButton", "Run a compact toolbar action."),
            FluentApi("ToolbarToggleButton", "Keep a toolbar action selected."),
            FluentApi("ToolbarDivider", "Separate toolbar action groups."),
            FluentApi("OverlayDrawer", "Reveal navigation over a scrim from the leading edge."),
            FluentApi("DrawerHeader", "Place a title at the top of a navigation drawer."),
            FluentApi("DrawerBody", "Fill the remaining drawer height with navigation content."),
        ),
        { FluentNavigationAndDisclosureExample() },
    ),
    OverlaysAndMedia(
        "Overlays and media", FluentCategory.Surfaces,
        "Explain, confirm and present media with anchored Fluent surfaces.",
        listOf(
            FluentApi("Popover", "Anchor a lightweight surface to a trigger."),
            FluentApi("Tooltip", "Explain a control after a short hover or focus delay."),
            FluentApi("TeachingPopover", "Teach a feature with a title, body and actions."),
            FluentApi("Toast", "Confirm an action in a transient 292dp surface."),
            FluentApi("Image", "Present media with a Fluent fit and clip."),
            FluentApi("FluentImageFit", "Choose Cover, Contain, Fill or None."),
            FluentApi("PopoverSurface", "Render the elevated 8dp-rounded popover surface."),
            FluentApi("TeachingPopoverSurface", "Render the 8dp-rounded teaching popover surface."),
            FluentApi("TooltipSurface", "Render the inverted 4dp-rounded tooltip bubble."),
            FluentApi("ToastHost", "Stack transient toasts at the bottom end."),
            FluentApi("ToastHostState", "Push and dismiss toasts programmatically."),
            FluentApi("FluentToastIntent", "Choose the toast status icon color."),
        ),
        { FluentOverlaysAndMediaExample() },
    ),
    DataTables(
        "Data tables", FluentCategory.Display,
        "Present sorted tables, hierarchical trees and selectable data grids.",
        listOf(
            FluentApi("Table", "Lay out Fluent header and body rows."),
            FluentApi("TableHeaderCell", "Expose sortable column headers."),
            FluentApi("Tree", "Disclose hierarchical content with indentation."),
            FluentApi("DataGrid", "Sort and select typed rows with column descriptors."),
            FluentApi("DataGridColumn", "Describe a column, comparator and cell renderer."),
            FluentApi("DataGridEmptyState", "Render a centered empty-table message."),
            FluentApi("TableHeader", "Group table header rows."),
            FluentApi("TableBody", "Group table data rows."),
            FluentApi("TableRow", "Render a 44dp row with selection and hover states."),
            FluentApi("TableCell", "Render an 8dp/16dp padded data cell."),
            FluentApi("TableSelectionCell", "Add a checkbox selection column."),
            FluentApi("FluentTableSortDirection", "Choose Ascending or Descending sort state."),
            FluentApi("TreeItem", "Nest a branch or leaf with expanded state."),
            FluentApi("TreeItemLayout", "Render the indented 32dp tree row."),
            FluentApi("FluentTreeItemType", "Choose a Leaf or Branch tree item."),
        ),
        { FluentDataTablesExample() },
    ),
    AdvancedInputs(
        "Advanced inputs", FluentCategory.Inputs,
        "Collect tags, choose one value and disclose explanatory help.",
        listOf(
            FluentApi("TagPicker", "Select multiple values rendered as dismissible tags."),
            FluentApi("Select", "Choose one value from a dropdown-style select."),
            FluentApi("InfoButton", "Reveal a short explanation from an information trigger."),
            FluentApi("Overflow", "Show the first items and put the rest in a menu."),
            FluentApi("OverflowItem", "Describe one overflow child by key and content."),
            FluentApi("OverflowScope", "Register overflow items inside the Overflow slot."),
            FluentApi("ColorPicker", "Choose a color from the Fluent swatch grid."),
        ),
        { FluentAdvancedInputsExample() },
    );

    fun matches(query: String): Boolean =
        title.contains(query, ignoreCase = true) || category.name.contains(query, ignoreCase = true) ||
            summary.contains(query, ignoreCase = true) || apis.any { it.name.contains(query, ignoreCase = true) }
}

internal val fluentFamilies = FluentFamily.entries.sortedBy { it.title }
internal val fluentCategories = fluentFamilies.groupBy { it.category }

@Composable
private fun FluentCompoundButtonsExample() {
    val created = rememberSaveable { mutableStateOf(0) }
    FluentSampleGroup("Document template") {
        CompoundButton(onClick = { created.value++ }, label = "New meeting notes", secondaryText = "Start with an agenda",
            icon = Icons.Add)
        FluentDetail("Documents created: ${created.value}")
    }
}

@Composable
private fun FluentToggleButtonsExample() {
    val pinned = rememberSaveable { mutableStateOf(false) }
    FluentSampleGroup("Project brief") {
        ToggleButton(pinned.value, { pinned.value = !pinned.value }, Modifier.semantics {
            label = "Pin project brief"
            checked = pinned.value
        }) { Text(if (pinned.value) "Unpin document" else "Pin document") }
        FluentDetail(if (pinned.value) "Pinned to the top" else "Sorted by date")
    }
}

@Composable
private fun FluentIconButtonsExample() {
    val tasks = rememberSaveable { mutableStateOf(0) }
    FluentSampleGroup("Task list") {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            IconButton(onClick = { tasks.value++ }, icon = Icons.Add, contentDescription = "Add a task")
            FluentDetail("Tasks: ${tasks.value}")
        }
    }
}

@Composable
private fun FluentCheckboxesExample() {
    FluentSampleGroup("Handoff attachments") {
        for (name in listOf("Design notes", "Source files")) {
            val included = rememberSaveable { mutableStateOf(name == "Design notes") }
            Checkbox(included.value, { included.value = it }, label = name)
        }
    }
}

@Composable
private fun FluentRadioButtonsExample() {
    val schedule = rememberSaveable { mutableStateOf("Daily") }
    FluentSampleGroup("Activity digest") {
        for (option in listOf("Daily", "Weekly", "Monthly")) {
            RadioButton(schedule.value == option, { schedule.value = option }, label = option)
        }
    }
}

@Composable
private fun FluentSwitchesExample() {
    val automatic = rememberSaveable { mutableStateOf(true) }
    FluentSampleGroup("Notebook backup") {
        Switch(automatic.value, { automatic.value = it }, label = "Automatic backup")
    }
}

@Composable
private fun FluentSlidersExample() {
    val volume = rememberSaveable { mutableStateOf(40) }
    FluentSampleGroup("Playback volume") {
        FluentDetail("${volume.value}%")
        Slider(volume.value.toFloat(), { volume.value = it.roundToInt() }, Modifier.semantics {
            role = SemanticsRole.Slider
            label = "Playback volume"
            stateDescription = "${volume.value}%"
        }, valueRange = 0f..100f)
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            Button(onClick = { volume.value = (volume.value - 10).coerceAtLeast(0) }, enabled = volume.value > 0) {
                Text("Quieter")
            }
            Button(onClick = { volume.value = (volume.value + 10).coerceAtMost(100) }, enabled = volume.value < 100) {
                Text("Louder")
            }
        }
    }
}

@Composable
private fun FluentTextFieldsExample() {
    val title = rememberSaveable { mutableStateOf("Field notebook") }
    val note = rememberSaveable { mutableStateOf("") }
    FluentSampleGroup("Project details") {
        val emptyTitle = title.value.isBlank()
        TextField(title.value, { title.value = it }, label = "Project title", placeholder = "Enter a title",
            isError = emptyTitle, validationMessage = if (emptyTitle) "A title is required." else null)
        TextField(note.value, { note.value = it }, label = "Notes", placeholder = "Add a note", singleLine = false)
    }
}

@Composable
private fun FluentSearchBoxesExample() {
    val query = rememberSaveable { mutableStateOf("") }
    val folders = remember { listOf("Briefs", "Design reviews", "Meeting notes", "Research") }
    FluentSampleGroup("Project folders") {
        SearchBox(query.value, { query.value = it }, placeholder = "Search folders")
        val matches = folders.filter { it.contains(query.value.trim(), ignoreCase = true) }
        if (matches.isEmpty()) FluentDetail("No matching folders")
        for (folder in matches) FluentDetail(folder)
    }
}

@Composable
private fun FluentCardsExample() {
    val expanded = rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth()) {
        FluentSampleGroup("Wayfinding study", Modifier.fillMaxWidth()) {
            FluentDetail("Station signage review")
            if (expanded.value) FluentDetail("Walk the east entrance and record where visitors pause.")
            Button(onClick = { expanded.value = !expanded.value }) {
                Text(if (expanded.value) "Hide details" else "Show details")
            }
        }
    }
}

@Composable
private fun FluentBadgesExample() {
    val unread = rememberSaveable { mutableStateOf(true) }
    val messages = rememberSaveable { mutableStateOf(9) }
    FluentSampleGroup("Status badge") {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            if (unread.value) Badge()
            FluentDetail(if (unread.value) "Unread update" else "Update read")
        }
        Button(onClick = { unread.value = !unread.value }) { Text(if (unread.value) "Mark as read" else "Mark unread") }
    }
    FluentSampleGroup("Counter badge") {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            FluentDetail("Inbox")
            CounterBadge(messages.value, max = 9)
        }
        FluentDetail("Unread messages: ${messages.value}")
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
            Button(onClick = { messages.value++ }) { Text("Add message") }
            Button(onClick = { messages.value = 0 }, enabled = messages.value > 0) { Text("Clear") }
        }
    }
}

@Composable
private fun FluentDividersExample() {
    val emphasized = rememberSaveable { mutableStateOf(false) }
    FluentSampleGroup("Meeting agenda") {
        FluentDetail("09:00   Design review")
        Divider(color = if (emphasized.value) FluentTheme.colors.brandBackground else FluentTheme.colors.neutralStroke2)
        FluentDetail("09:30   Planning")
        Button(onClick = { emphasized.value = !emphasized.value }) {
            Text(if (emphasized.value) "Use neutral divider" else "Emphasize divider")
        }
    }
}

@Composable
private fun FluentSampleGroup(
    title: String,
    modifier: Modifier = Modifier.fillMaxWidth().padding(bottom = FluentTheme.spacing.l),
    content: @Composable () -> Unit,
) {
    FlowRow(
        modifier = modifier,
        maxItemsInEachRow = 1,
        verticalArrangement = VerticalArrangement.spacedBy(FluentTheme.spacing.s),
    ) {
        Text(title, color = FluentTheme.colors.neutralForeground1, style = FluentTheme.typography.subtitle2)
        content()
    }
}

@Composable
private fun FluentDetail(text: String) {
    Text(text, color = FluentTheme.colors.neutralForeground1, style = FluentTheme.typography.body1)
}

@Composable
private fun FluentButtonsExample() {
    val compact = rememberSaveable { mutableStateOf(false) }
    FluentSampleGroup("Density") {
        Switch(compact.value, { compact.value = it }, label = "Compact density")
    }
    FluentTheme(
        colorScheme = FluentTheme.colors,
        typography = FluentTheme.typography,
        spacing = FluentTheme.spacing,
        radii = FluentTheme.radii,
        density = if (compact.value) FluentDensity.Compact else FluentDensity.Comfortable,
    ) {
        for (appearance in FluentButtonAppearance.entries) {
            val pages = rememberSaveable { mutableStateOf(0) }
            FluentSampleGroup(appearance.name) {
                Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                    Button(onClick = { pages.value++ }, icon = Icons.Add, appearance = appearance,
                        modifier = Modifier.semantics { label = "Add a page with the ${appearance.name.lowercase()} button" }) {
                        Text("Add page")
                    }
                    FluentDetail("Pages: ${pages.value}")
                }
            }
        }
    }
}

@Composable
private fun FluentSplitButtonExample() {
    val choosing = rememberSaveable { mutableStateOf(false) }
    val format = rememberSaveable { mutableStateOf("PDF") }
    val exports = rememberSaveable { mutableStateOf(0) }
    val lastExport = rememberSaveable { mutableStateOf("") }
    FluentSampleGroup("Export document") {
        SplitButton(
            onClick = {
                exports.value++
                lastExport.value = "Export ${exports.value} saved as ${format.value}"
                choosing.value = false
            },
            onMenuClick = { choosing.value = !choosing.value },
            menuLabel = "Choose export format",
            menuModifier = Modifier.semantics { stateDescription = if (choosing.value) "Expanded" else "Collapsed" },
        ) { Text("Export ${format.value}") }
        if (choosing.value) {
            Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                for (option in listOf("PDF", "Text")) {
                    Button(onClick = { format.value = option; choosing.value = false }) { Text(option) }
                }
            }
        }
        FluentDetail(lastExport.value.ifEmpty { "Ready to export" })
    }
}

@Composable
private fun FluentPeopleExample() {
    val name = rememberSaveable { mutableStateOf("Maya Chen") }
    val displayName = name.value.trim().ifEmpty { "Guest" }
    val colors = FluentTheme.colors
    val teamImage = remember(colors.brandBackground, colors.onBrand) {
        val brand = colors.brandBackground.toArgb()
        val ink = colors.onBrand.toArgb()
        ImageBitmap(32, 32, IntArray(32 * 32) { index ->
            val distance = abs(index % 32 - 16) + abs(index / 32 - 16)
            if (distance in 6..10) ink else brand
        })
    }
    FluentSampleGroup("Initials avatar") {
        TextField(name.value, { name.value = it }, label = "Display name", placeholder = "Enter a name")
        Avatar(displayName, Modifier.semantics { role = SemanticsRole.Image; contentDescription = displayName })
    }
    FluentSampleGroup("Image avatar") {
        Avatar("Studio team logo", image = teamImage)
    }
    FluentSampleGroup("Persona") {
        Persona(displayName, secondaryText = "Project designer")
    }
}

@Composable
private fun FluentMessageBarsExample() {
    for (intent in FluentMessageBarIntent.entries) {
        val shown = rememberSaveable { mutableStateOf(true) }
        val message = when (intent) {
            FluentMessageBarIntent.Info -> "Only teammates can edit this draft."
            FluentMessageBarIntent.Success -> "Your changes have been saved."
            FluentMessageBarIntent.Warning -> "This link expires tomorrow."
            FluentMessageBarIntent.Error -> "The attachment exceeds the size limit."
        }
        FluentSampleGroup(intent.name) {
            if (shown.value) MessageBar(intent, title = "Shared document") { Text(message, style = FluentTheme.typography.body1) }
            Button(onClick = { shown.value = !shown.value }, modifier = Modifier.semantics {
                label = "${if (shown.value) "Dismiss" else "Show"} ${intent.name.lowercase()} message"
            }) { Text(if (shown.value) "Dismiss" else "Show message") }
        }
    }
}

@Composable
private fun FluentProgressExample() {
    val files = rememberSaveable { mutableStateOf(1) }
    val connecting = rememberSaveable { mutableStateOf(true) }
    FluentSampleGroup("Determinate progress bar") {
        FluentDetail("Files transferred: ${files.value} of 4")
        ProgressBar(value = files.value / 4f)
        Button(onClick = { files.value = (files.value + 1) % 5 }) {
            Text(if (files.value == 4) "Start again" else "Transfer next file")
        }
    }
    FluentSampleGroup("Indeterminate bar and spinner") {
        if (connecting.value) {
            ProgressBar()
            Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp)) {
                Spinner()
                FluentDetail("Connecting to storage")
            }
        } else {
            FluentDetail("Connection canceled")
        }
        Button(onClick = { connecting.value = !connecting.value }) {
            Text(if (connecting.value) "Cancel connection" else "Connect again")
        }
    }
}


@Composable
private fun FluentMenusExample() {
    val selected = remember { mutableStateOf("All files") }
    val anchor = remember { mutableStateOf(Rect.Empty) }
    val open = remember { mutableStateOf(false) }
    val close = { open.value = false }
    FluentSampleGroup("Filter documents") {
        Row(horizontalArrangement = HorizontalArrangement.spacedBy(8.dp), verticalAlignment = Alignment.Center) {
            Button(onClick = { open.value = true }, modifier = Modifier.onPlaced {
                val bounds = it.boundsInRoot()
                if (anchor.value != bounds) anchor.value = bounds
            }) { Text("View") }
            FluentDetail("Showing: ${selected.value}")
        }
    }
    if (open.value) {
        Menu(onDismissRequest = close, anchor = anchor.value) {
            MenuPopover {
                MenuList {
                    MenuItem("All files", onClick = { selected.value = "All files"; close() })
                    MenuItem("Recent files", onClick = { selected.value = "Recent files"; close() })
                    MenuDivider()
                    MenuItem("Shared with me", onClick = { selected.value = "Shared with me"; close() })
                }
            }
        }
    }
}

@Composable
private fun FluentDialogsExample() {
    val deleted = remember { mutableStateOf(false) }
    val open = remember { mutableStateOf(false) }
    val close = { open.value = false }
    FluentSampleGroup("Remove a workspace") {
        Button(onClick = { open.value = true }) { Text("Open dialog") }
        FluentDetail(if (deleted.value) "Workspace deleted" else "Deletion is permanent")
    }
    if (open.value) {
        Dialog(onDismissRequest = close) {
            DialogSurface {
                DialogBody {
                    DialogTitle("Delete workspace?")
                    DialogContent("This permanently removes the workspace, its files, and its member access.")
                    DialogActions {
                        Button(onClick = close, appearance = FluentButtonAppearance.Secondary) { Text("Cancel") }
                        Button(onClick = { deleted.value = true; close() }, appearance = FluentButtonAppearance.Primary) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }
}
