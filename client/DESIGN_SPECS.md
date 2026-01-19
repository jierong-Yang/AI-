# Frontend Design Specifications & UI Component Library

## 1. Overview
This document outlines the design specifications and component library usage for the Student Grade Management System. The system adopts a modern, clean, and responsive design language based on **Vue 3** and **Element Plus**.

## 2. Visual Design System

### 2.1 Color Palette
We use a semantic color system to ensure consistency and meaning.

| Token | Value | Usage |
|-------|-------|-------|
| `--primary-color` | `#409EFF` | Primary actions, links, active states |
| `--secondary-color` | `#67C23A` | Success states, secondary actions |
| `--warning-color` | `#E6A23C` | Warnings, caution alerts |
| `--danger-color` | `#F56C6C` | Errors, destructive actions |
| `--info-color` | `#909399` | Neutral information |
| `--text-color-primary` | `#303133` | Main content text |
| `--text-color-regular` | `#606266` | Secondary text, labels |
| `--bg-color-base` | `#F5F7FA` | Page background |
| `--bg-color-white` | `#FFFFFF` | Card/Container background |

### 2.2 Typography
- **Font Family**: `Inter, 'Helvetica Neue', Helvetica, 'PingFang SC', 'Microsoft YaHei', Arial, sans-serif`
- **Base Size**: 14px
- **Hierarchy**:
  - Headings: 18px/20px (Bold)
  - Body: 14px
  - Small: 12px

### 2.3 Spacing & Layout
- **Global Padding**: 20px (`.app-container`)
- **Card Padding**: 20px
- **Sidebar Width**: 220px (Expanded), 64px (Collapsed)
- **Header Height**: 60px

## 3. Component Library
The project utilizes **Element Plus** as the core UI library.

### 3.1 Common Components
- **Buttons** (`el-button`): Use `type` prop for semantic coloring.
- **Forms** (`el-form`, `el-input`, `el-select`): Standardized form layouts.
- **Tables** (`el-table`): Used for data display, supports sorting and pagination.
- **Cards** (`el-card`): Used to group content. All cards should use `shadow="hover"` for better interactivity.
- **Dialogs** (`el-dialog`): For modal interactions.

### 3.2 Custom Utility Classes
Defined in `src/style.css`:
- `.app-container`: Main content wrapper with padding and min-height.
- `.card-box`: (Alternative to el-card) Custom card style with transitions.
- `.flex-center`: Flexbox centering helper.
- `.flex-between`: Flexbox space-between helper.
- `.mt-20`: Margin top 20px.

### 3.3 Icons
We use `@element-plus/icons-vue`.
Usage:
```vue
<el-icon><Edit /></el-icon>
```

## 4. Interaction & Experience

### 4.1 Page Transitions
- **Fade Transform**: Pages transition smoothly using `fade-transform` animation.
- **Loading Indicator**: `NProgress` bar at the top of the screen during route changes.

### 4.2 Feedback
- **Loading States**: Tables and buttons should show loading state during async operations.
- **Notifications**: Use `ElMessage` for transient feedback (Success/Error).
- **Confirmations**: Use `ElMessageBox` for critical actions (Delete).

## 5. Compatibility & Performance

### 5.1 Browser Support
- Chrome (Latest)
- Firefox (Latest)
- Edge (Latest)
- Safari (Latest)

### 5.2 Performance Guidelines
- **Lazy Loading**: Routes are lazy-loaded to reduce initial bundle size.
- **Asset Optimization**: Images and static assets should be compressed.
- **Code Splitting**: Vue Router automatically handles code splitting for views.

## 6. Implementation Checklist
- [x] Global CSS Variables
- [x] Responsive Layout (Sidebar collapse)
- [x] NProgress Integration
- [x] Card-based UI Standardization
- [x] Login Page Redesign (Minimalist Style)
