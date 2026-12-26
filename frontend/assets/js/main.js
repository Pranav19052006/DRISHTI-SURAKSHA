/* ============================================================================
   DRISHTI SURAKSHA - Frontend Entry Script (Part 1)
   ============================================================================ */

document.addEventListener("DOMContentLoaded", () => {
    const exploreBtn = document.getElementById("exploreDashboardBtn");
    if (exploreBtn) {
        exploreBtn.addEventListener("click", () => {
            console.info("DRISHTI SURAKSHA: Navigating to dashboard overview section.");
        });
    }
});
