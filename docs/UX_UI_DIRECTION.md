# NOVA AI — UX/UI Direction

**Document status:** Approved design direction; low-fidelity wireframes in progress  
**Product:** NOVA AI  
**Design objective:** Create a recognizable assistant experience with its own visual identity and interaction patterns, rather than copying the familiar layout of other AI chat products.

## 1. Approved design direction: “Dark Premium Productivity Workspace”

The owner selected the second concept direction and asked to begin. NOVA should feel like a premium, futuristic productivity workspace: visually distinctive, but clean, practical, and easy to use.

- **Primary appearance:** Dark Premium (dark-first).
- **Personality:** Futuristic + Premium Minimal.
- **Accent palette:** Electric Violet + Cyan, used selectively for active states, focus, and primary actions.
- **Brand motif:** NOVA mark with a subtle pulse/orbit treatment for listening, thinking, generating, and completion states.
- **Canvas:** Deep midnight/ink surfaces with layered panels and restrained gradients.
- **Typography:** Readable sans-serif, clear hierarchy, generous line spacing.
- **Shapes:** Precise cards and panels with soft corners; avoid excessive pill shapes.
- **Motion:** Short, purposeful transitions only; respect reduced-motion preferences.
- **Accessibility:** Strong contrast, keyboard navigation, visible focus, readable type, and screen-reader labels.

## 2. Product principle: a workspace, not just a chat box

Chat is central, but users must be able to move naturally between conversations, documents, coding, image understanding, voice, and research without losing their active task.

The **NOVA Workbench** is the product's central work area:
1. A clear intent field to ask, create, upload, or start a task.
2. A capability navigation rail for Chat, Documents, Code, Vision, Voice, and Research.
3. A contextual work area that adapts to the active task.
4. Recent work and history that can be collapsed when not needed.
5. Visible activity/status information showing what NOVA is doing and which files or sources are involved.

## 3. Main screens

- Welcome / onboarding and privacy choices.
- Sign in / create account.
- Home dashboard / Workbench.
- Chat workspace.
- Document workspace.
- Coding workspace.
- Image understanding workspace.
- Voice workspace.
- Web research workspace with citations.
- Memory and privacy settings.
- Account, subscription, and general settings.
- Protected admin panel.

## 4. Responsive behavior

- **Mobile:** task-first single-column layout, compact bottom navigation or capability switcher, full-screen task area, and accessible primary input.
- **Tablet:** adaptive split view where it improves the task.
- **Desktop:** collapsible left navigation, central work area, and optional contextual side panel.
- Each breakpoint must be deliberately designed; do not merely shrink desktop screens.

## 5. UX and reliability rules

- No decorative control may appear functional unless it works.
- Every asynchronous action needs loading, empty, success, and error states as applicable.
- Preserve drafts and task context when switching capabilities.
- Ask before consequential actions such as deletion, external data transfer, or paid operations.
- Disclose provider limitations and never report success after a failed operation.
- Keep privacy and memory controls easy to find.
- Use progressive disclosure for advanced controls.

## 6. Design approval and implementation gates

1. **Visual direction:** approved by owner — Dark Premium, Futuristic + Premium Minimal, Electric Violet + Cyan.
2. Low-fidelity wireframes for Home, Chat, and Workbench — prepared for owner review.
3. Owner approval of navigation and interaction flows.
4. Design tokens and reusable component system.
5. High-fidelity responsive screen designs.
6. Accessibility and usability review.
7. Frontend implementation and real backend integration.

Frontend coding must not begin until the wireframes, navigation, and core flows are approved.

## 7. Non-goals

- Do not copy another assistant's screen layout or branding.
- Do not add decorative animation that slows down work.
- Do not prioritize novelty over accessibility or speed.
- Do not treat a static mockup as a completed product feature.

**Current status:** Visual direction approved. Low-fidelity wireframes are the next deliverable; no frontend implementation has started.
