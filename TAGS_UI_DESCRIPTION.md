# Tags UI Description

## TagsActivity Layout Structure

### Toolbar
- **Background**: Blue (#2196F3)
- **Back button**: White arrow icon
- **Title**: "Tags" (white text, bold, 20sp)
- **Menu button**: Three dots icon (white)

### Main Content Area

#### When NO tags exist (Empty State):
```
┌─────────────────────────────────────┐
│              Toolbar                │
├─────────────────────────────────────┤
│                                     │
│                                     │
│          [Robot Image]              │
│        (no_tag.xml vector)          │
│                                     │
│   "It looks like you haven't        │
│    created any tags yet!"           │
│                                     │
│                                     │
│                                     │
│                              [+]    │ ← FAB
└─────────────────────────────────────┘
```

#### When tags exist:
```
┌─────────────────────────────────────┐
│              Toolbar                │
├─────────────────────────────────────┤
│ ┌─────────────────────────────────┐ │
│ │ [#] #work                    ⋮  │ │ ← Tag item
│ │     5 notes                     │ │
│ └─────────────────────────────────┘ │
│ ┌─────────────────────────────────┐ │
│ │ [#] #personal                ⋮  │ │
│ │     3 notes                     │ │
│ └─────────────────────────────────┘ │
│ ┌─────────────────────────────────┐ │
│ │ [#] #project                 ⋮  │ │
│ │     1 note                      │ │
│ └─────────────────────────────────┘ │
│                                     │
│                              [+]    │ ← FAB
└─────────────────────────────────────┘
```

### Empty State Details:
- **Image**: 180dp x 180dp, alpha 0.7
- **Text**: 18sp, bold, centered
- **Colors**: 
  - Background: White (#FFFFFF)
  - Text: Primary text color (#212121)
  - Image: Uses vector colors from no_tag.xml

### Tag Item Details:
- **Card**: Rounded corners (12dp), elevation 2dp
- **Icon**: Tag icon (#2196F3 tint)
- **Tag name**: 16sp, bold, with # prefix
- **Note count**: 12sp, secondary text color
- **Menu**: Three dots, clickable

### FAB (Floating Action Button):
- **Position**: Bottom right, 16dp margin
- **Color**: Blue (#2196F3)
- **Icon**: Plus icon (white)
- **Action**: Create new tag

### Context Menu (on tag menu click):
- **Edit**: Edit tag name/color
- **Delete**: Delete tag with confirmation

### Navigation:
- **From**: MainActivity drawer → "Tags"
- **To**: MainActivity with tag filter (when tag clicked)

### Empty State Vector (no_tag.xml):
- Robot character with question marks
- Orange/yellow accent colors
- Professional, friendly design
- Matches app's visual style

This implementation provides a clean, Material Design interface for tag management with proper empty states and user feedback.
