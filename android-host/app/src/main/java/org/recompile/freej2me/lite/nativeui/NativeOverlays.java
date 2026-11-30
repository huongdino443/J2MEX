package org.recompile.freej2me.lite.nativeui;

import org.recompile.freej2me.lite.R;
import org.recompile.freej2me.lite.GlassEffectLevels;

import android.content.Context;
import android.view.ContextThemeWrapper;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import eightbitlab.com.blurview.BlurTarget;
import eightbitlab.com.blurview.BlurView;
import java.util.ArrayList;
import org.recompile.freej2me.protocol.NativeScreen;

/** Native command popup and Alert/progress presentation; never writes Canvas pixels. */
public final class NativeOverlays {
    private static final int OUTSIDE_DIM_COLOR = 0x4D000000;
    private static final int GAMEPAD_COMMAND_SAFE_GAP_DP = 8;
    public interface Events { void send(NativeScreen.Event event); }
    public interface GlassListener {
        void onPopupBlurChanged(BlurView blurView, boolean shown, int cornerRadiusDp);
    }
    private final Context context;
    private final Events events;
    private final GlassListener glassListener;
    private final BlurTarget popupBlurTarget;
    private final BlurTarget gameplayBlurTarget;
    private final FrameLayout dimHost;
    private NativeScreen shown;
    private PopupWindow popup;
    private NativeGlassPopupSurface popupGlass;
    private View dimLayer;
    private ListView list;
    private int focus;
    private long sequence;
    private boolean programmatic;

    public NativeOverlays(Context context, Events events, BlurTarget popupBlurTarget,
            BlurTarget gameplayBlurTarget, FrameLayout dimHost,
            GlassListener glassListener) {
        this.context = new ContextThemeWrapper(context, R.style.NativeLcdUiTheme);
        this.events = events;
        this.popupBlurTarget = popupBlurTarget;
        this.gameplayBlurTarget = gameplayBlurTarget;
        this.dimHost = dimHost;
        this.glassListener = glassListener;
    }

    private int dp(int n) { return Math.round(n * context.getResources().getDisplayMetrics().density); }
    private void bind(NativeScreen next) {
        if (shown == null || shown.epoch != next.epoch) sequence = next.acknowledgedSequence;
        else sequence = Math.max(sequence, next.acknowledgedSequence);
        shown = next;
    }
    public void showCommands(NativeScreen next, View anchor, int bottomInset,
            boolean gameplayVisible, int landscapeLeftSafeInset,
            boolean landscapeWideDisplay) {
        boolean same = shown != null && shown.epoch == next.epoch
                && popup != null && popup.isShowing();
        if (!same) clear();
        bind(next);

        final ArrayList<NativeScreen.Action> actions = new ArrayList<>(next.commands);
        android.graphics.Rect visibleFrame = new android.graphics.Rect();
        anchor.getWindowVisibleDisplayFrame(visibleFrame);
        int[] anchorLocation = new int[2];
        anchor.getLocationOnScreen(anchorLocation);
        int leftInset = Math.max(dp(8), anchorLocation[0] - visibleFrame.left);
        boolean landscape = visibleFrame.width() > visibleFrame.height();
        int topInset = dp(8);
        int popupBottomInset = Math.max(0, bottomInset) + (landscape ? topInset : 0);
        if (landscape && landscapeWideDisplay) {
            int[] hostLocation = new int[2];
            if (dimHost != null) dimHost.getLocationOnScreen(hostLocation);
            int desiredScreenLeft = visibleFrame.left + leftInset;
            // Insets are window-local; showAtLocation offsets are relative to
            // the host, so convert before adding the extra landscape breathing room.
            int safeScreenLeft = Math.max(visibleFrame.left,
                    hostLocation[0] + Math.max(0, landscapeLeftSafeInset))
                    + dp(GAMEPAD_COMMAND_SAFE_GAP_DP);
            leftInset = Math.max(0,
                    Math.max(desiredScreenLeft, safeScreenLeft) - hostLocation[0]);
        }
        int width = NativeUiStyle.commandMenuWidth(
                context, visibleFrame.width(), leftInset);
        int availableHeight = Math.max(0,
                visibleFrame.height() - popupBottomInset - topInset);
        int height = NativeUiStyle.menuHeight(context, actions.size(), availableHeight);

        if (!same) {
            focus = 0;
            list = new ListView(context);
            BlurTarget blurTarget = gameplayVisible && gameplayBlurTarget != null
                    ? gameplayBlurTarget : popupBlurTarget;
            if (NativeUiStyle.isFrostedGlassEnabled() && blurTarget != null) {
                list.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                popupGlass = new NativeGlassPopupSurface(context, blurTarget, list,
                        NativeUiStyle.MENU_RADIUS_DP, false, GlassEffectLevels.LEVEL_1);
            } else {
                list.setBackground(NativeUiStyle.menuSurface(context));
                popupGlass = null;
            }
            list.setClipToOutline(true);
            list.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            list.setPadding(dp(1), dp(1), dp(1), dp(1));
            list.setDivider(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            list.setDividerHeight(0);
            View popupContent = popupGlass == null ? list : popupGlass;
            popup = new PopupWindow(popupContent, width, height, false);
            popup.setBackgroundDrawable(new ColorDrawable(android.graphics.Color.TRANSPARENT));
            popup.setElevation(dp(8));
            popup.setOutsideTouchable(false);
            popup.setOnDismissListener(() -> {
                removeDimLayer();
                if (popupGlass != null) {
                    popupGlass.stopBlur();
                    if (glassListener != null)
                        glassListener.onPopupBlurChanged(popupGlass.blurView(), false,
                                NativeUiStyle.MENU_RADIUS_DP);
                }
                popupGlass = null;
                popup = null;
                list = null;
                if (!programmatic) dispatch(NativeScreen.Event.BACK, 0);
            });
            list.setOnItemClickListener((parent, view, position, id) -> select(position));
        } else {
            popup.setWidth(width);
            popup.setHeight(height);
        }
        focus = Math.max(0, Math.min(focus, actions.size() - 1));
        list.setAdapter(new ArrayAdapter<NativeScreen.Action>(context, android.R.layout.simple_list_item_1, actions) {
            @Override public View getView(int position, View recycled, ViewGroup parent) {
                TextView view = (TextView)super.getView(position, recycled, parent);
                view.setText(actions.get(position).label);
                view.setTextColor(NativeUiStyle.menuPrimaryText(context));
                view.setTextSize(16);
                view.setSingleLine(true);
                view.setEllipsize(android.text.TextUtils.TruncateAt.END);
                view.setMinHeight(dp(NativeUiStyle.COMMAND_MENU_ROW_HEIGHT_DP));
                view.setPadding(dp(18), dp(10), dp(18), dp(10));
                view.setBackground(NativeUiStyle.commandMenuRow(context));
                view.setSelected(position == focus);
                return view;
            }
        });
        if (!same) showDimLayer();
        if (!same) {
            popup.showAtLocation(anchor, Gravity.BOTTOM | Gravity.LEFT,
                    leftInset, popupBottomInset);
        } else {
            popup.update(leftInset, popupBottomInset, width, height);
        }
        if (!same && popupGlass != null) {
            if (glassListener != null)
                glassListener.onPopupBlurChanged(popupGlass.blurView(), true,
                        NativeUiStyle.MENU_RADIUS_DP);
            popupGlass.invalidateBlur();
        }
        list.setSelection(focus);
    }

    public void refreshForCurrentViewport(View anchor, int bottomInset,
            boolean gameplayVisible, int landscapeLeftSafeInset,
            boolean landscapeWideDisplay) {
        if (shown == null || popup == null || !popup.isShowing()) return;
        showCommands(shown, anchor, bottomInset, gameplayVisible,
                landscapeLeftSafeInset, landscapeWideDisplay);
    }

    private void showDimLayer() {
        if (dimHost == null) return;
        removeDimLayer();
        dimLayer = new View(context);
        dimLayer.setBackgroundColor(OUTSIDE_DIM_COLOR);
        dimLayer.setClickable(true);
        dimLayer.setOnClickListener(view -> back());
        dimHost.addView(dimLayer, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void removeDimLayer() {
        if (dimLayer != null && dimLayer.getParent() instanceof ViewGroup)
            ((ViewGroup) dimLayer.getParent()).removeView(dimLayer);
        dimLayer = null;
    }
    private void select(int position) {
        if (shown == null || position < 0 || position >= shown.commands.size()) return;
        int id = shown.commands.get(position).id;
        dispatch(NativeScreen.Event.COMMAND, id);
        closePopup();
    }
    public boolean key(int code, boolean down) {
        if (!isOpen()) return false;
        if (!down) return true;
        if (code == -1 || code == 50) focus--;
        else if (code == -2 || code == 56) focus++;
        else if (code == -6 || code == -5 || code == 53) { select(focus); return true; }
        else if (code == -7) { back(); return true; }
        else return true;
        int count = shown.commands.size();
        if (count > 0) focus = (focus + count) % count;
        ((BaseAdapter)list.getAdapter()).notifyDataSetChanged();
        list.setSelection(focus);
        return true;
    }
    public boolean back() {
        if (isOpen()) {
            dispatch(NativeScreen.Event.BACK, 0); closePopup(); return true;
        }
        return false;
    }
    private boolean isOpen() {
        return popup != null && popup.isShowing();
    }
    private void dispatch(int action, int target) {
        if (shown == null) return;
        NativeScreen.Event event = new NativeScreen.Event();
        event.epoch = shown.epoch; event.sequence = ++sequence; event.action = action; event.target = target;
        events.send(event);
    }
    private void closePopup() {
        programmatic = true;
        if (popup != null) popup.dismiss();
        removeDimLayer();
        if (popupGlass != null) {
            popupGlass.stopBlur();
            if (glassListener != null)
                glassListener.onPopupBlurChanged(popupGlass.blurView(), false,
                        NativeUiStyle.MENU_RADIUS_DP);
        }
        popupGlass = null;
        popup = null; list = null;
        programmatic = false;
    }
    public void clear() {
        closePopup();
        shown = null;
    }
}
