# NOVA AI — UX/UI Direction

**Document status:** Initial design proposal for owner review  
**Product:** NOVA AI  
**Design objective:** Create a recognizable assistant experience with its own visual identity and interaction patterns, rather than copying the familiar layout of other AI chat products.

## 1. Design principle: NOVA is a workspace, not just a chat box

The experience should feel like a calm, intelligent command space. Chat is central, but users should also be able to move naturally between tasks, documents, research, coding, images, and voice without feeling that they have opened unrelated tools.

The design must be distinctive, but clarity and usability take priority over decoration. Avoid claiming that any visual idea is unlike every product in the world; instead, establish a coherent NOVA identity and test it with users.

## 2. Proposed visual identity — “NOVA Luminous Workspace”

- **Canvas:** deep midnight/ink surfaces for the main workspace, balanced with warm off-white surfaces where long-form reading benefits from them.
- **Signature accent:** a restrained electric-lilac to cyan light gradient, used only for active intelligence states and key actions.
- **Signature motif:** a small “NOVA pulse” — a custom orbit/radiance mark that changes state for listening, thinking, generating, and completed work. It must remain subtle and never become distracting.
- **Typography:** highly readable sans-serif for interface text, with clear hierarchy and generous line spacing.
- **Shapes:** rounded but not generic pill-everywhere; use a distinctive mix of precise panels, soft corners, and thin luminous separators.
- **Motion:** short, purposeful transitions; no constant animations. Respect reduced-motion settings.
- **Accessibility:** strong contrast, keyboard navigation, visible focus, readable type, and screen-reader labels.

## 3. Signature interaction

Instead of a conventional chat-only home screen, explore a **NOVA Workbench**:

1. A focused central “intent field” where a user can ask, create, upload, or start a task.
2. A compact capability rail for Chat, Documents, Code, Vision, Voice, and Research.
3. A contextual work area that changes to fit the task, while preserving conversation context.
4. A collapsible history and workspace panel, not a permanently dominant sidebar.
5. A clear activity/status surface that shows what NOVA is doing and what sources or files it is using.

The user should always understand:
- What task is active.
- What NOVA is doing.
- Which files or sources are involved.
- What has been saved.
- What requires the user's permission or approval.

## 4. Key screens to design

- Welcome / onboarding: explain NOVA's value and privacy choices.
- Sign in / create account.
- Workbench home: intent field, capability rail, recent work, and quick actions.
- Chat workspace: readable conversation, attachments, tool/activity status, and follow-up input.
- Document workspace: document preview, extracted outline, questions, and cited answers.
- Coding workspace: code-focused layout, explanation, review, and safe test results.
- Image workspace: image preview with question-and-answer area.
- Voice workspace: listening/speaking state with clear microphone permission controls.
- Research workspace: source list, evidence summary, and citations.
- Memory and privacy settings: inspect, edit, and delete user-controlled memory.
- Account, subscription, and settings.
- Admin panel: separate protected administrative experience.

## 5. Responsive behavior

- **Mobile:** task-first layout, compact capability switcher, full-screen work area, and easy one-handed access to the intent field.
- **Tablet:** adaptive split view where useful.
- **Desktop:** workbench with collapsible navigation and contextual panels.
- Do not simply shrink the desktop layout; design each breakpoint deliberately.

## 6. UX rules

- Never show a control that appears functional but has no working behavior.
- Show loading, empty, success, and error states for every asynchronous action.
- Keep the user's current task and draft safe when switching capabilities.
- Ask before consequential actions such as deleting content, sending data to external services, or starting paid operations.
- Explain provider limitations and avoid pretending a task completed when it failed.
- Keep privacy and memory controls easy to find.
- Use progressive disclosure: expose essential controls first and advanced settings when needed.

## 7. Design process and approval gates

1. Confirm this direction and collect the owner's visual preferences.
2. Produce low-fidelity wireframes for the main user journeys.
3. Review navigation and interaction flows before visual polish.
4. Create the design tokens and component system.
5. Produce high-fidelity responsive screen designs.
6. Review accessibility and usability.
7. Only then implement the frontend and connect real backend behavior.

## 8. Initial design decisions requiring owner approval

- Whether the primary canvas should be dark-first or light-first.
- Whether the signature accent should be lilac-cyan or another palette.
- Whether the NOVA Workbench concept is the preferred home experience.
- Whether the overall personality should feel futuristic, premium/minimal, or warm/friendly.

## 9. Non-goals

- Do not copy another assistant's screen layout or branding.
- Do not add decorative animation that slows down work.
- Do not prioritize novelty over accessibility or speed.
- Do not treat a static mockup as a completed product feature.

**Current status:** Design direction drafted; not yet approved. Wireframes and implementation have not started.
