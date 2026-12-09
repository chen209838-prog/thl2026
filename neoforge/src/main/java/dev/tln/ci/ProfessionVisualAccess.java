package dev.tln.ci;

/** Entity-local display state that is neither saved nor copied on conversion. */
public interface ProfessionVisualAccess {
    NativeProfessionVisuals.State tln$professionVisual();
    void tln$setProfessionVisual(NativeProfessionVisuals.State state);
}
