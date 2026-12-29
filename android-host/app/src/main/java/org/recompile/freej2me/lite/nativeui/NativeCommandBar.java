package org.recompile.freej2me.lite.nativeui;

import org.recompile.freej2me.lite.AppLocalization;
import org.recompile.freej2me.lite.AppPopupDimLayer;
import org.recompile.freej2me.lite.NavigationGlassEdgeView;
import org.recompile.freej2me.lite.SoftShadowCardDrawable;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Rect;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import eightbitlab.com.blurview.BlurTarget;
import java.util.ArrayList;
import java.util.List;

/** phoneME-iOS-style left action / right soft-key command bar. */
public final class NativeCommandBar extends LinearLayout {
    public interface PopupDimListener {
        void onDimChanged(Object source, float amount);
    }

    private static final float COMMAND_POPUP_DIM_AMOUNT = 0.58f;
    private static final int SECONDARY_BUTTON_FACE = 0xFF172235;

    public static final class Action {
        public final int id;
        public final int type;
        public final int priority;
        public final String label;

        public Action(int id, int type, int priority, String label) {
            this.id = id;
            this.type = type;
            this.priority = priority;
            this.label = label == null ? "" : label;
        }
    }

    public interface Listener {
        void onCommand(int id);
    }

    private final Listener listener;
    private final BlurTarget popupBlurTarget;
    private final LinearLayout row;
    private final View divider;
    private final List<Action> contextActions = new ArrayList<>();
    private final List<Action> configuredActions = new ArrayList<>();
    private View contextAnchor;
    private PopupWindow activeMenuPopup;
    private View activeMenuAnchor;
    private List<Action> activeMenuActions = new ArrayList<>();
    private FrameLayout popupDimHost;
    private PopupDimListener popupDimListener;
    private AppPopupDimLayer activeMenuDimLayer;

    private static final class MenuGeometry {
        final int width;
        final int height;
        final int horizontalOffset;
        final int verticalOffset;

        MenuGeometry(int width, int height, int horizontalOffset, int verticalOffset) {
            this.width = width;
            this.height = height;
            this.horizontalOffset = horizontalOffset;
            this.verticalOffset = verticalOffset;
        }
    }

    public NativeCommandBar(Context context, Listener listener) {
        this(context, listener, 16, NativeUiStyle.COMMAND_DIVIDER_INSET_DP, null);
    }

    public NativeCommandBar(Context context, Listener listener, int horizontalInset) {
        this(context, listener, horizontalInset,
                NativeUiStyle.COMMAND_DIVIDER_INSET_DP, null);
    }

    public NativeCommandBar(Context context, Listener listener, int horizontalInset,
            int dividerInset) {
        this(context, listener, horizontalInset, dividerInset, null);
    }

    public NativeCommandBar(Context context, Listener listener, int horizontalInset,
            int dividerInset, BlurTarget popupBlurTarget) {
        super(context);
        this.listener = listener;
        this.popupBlurTarget = popupBlurTarget;
        setOrientation(VERTICAL);
        setClipChildren(false);
        setClipToPadding(false);
        setBackgroundColor(NativeUiStyle.backgroundColor(
                NativeUiStyle.GROUPED_BACKGROUND));

        divider = new View(context);
        divider.setBackgroundColor(NativeUiStyle.dividerColor());
        LayoutParams dividerParams = new LayoutParams(-1, dp(1));
        dividerParams.leftMargin = dp(dividerInset);
        dividerParams.rightMargin = dp(dividerInset);
        addView(divider, dividerParams);

        row = new LinearLayout(context);
        row.setOrientation(HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        row.setPadding(dp(horizontalInset), dp(10), dp(horizontalInset), dp(10));
        addView(row, new LayoutParams(-1, dp(72)));
        setVisibility(GONE);
    }

    public void setActions(List<Action> actions) {
        configuredActions.clear();
        if (actions != null) configuredActions.addAll(actions);
        row.removeAllViews();
        contextActions.clear();
        contextAnchor = null;
        if (configuredActions.isEmpty()) {
            setVisibility(GONE);
            return;
        }

        actions = configuredActions;
        List<Action> right = new ArrayList<>();
        for (Action action : actions) {
            if (isNegativeSoftKey(action.type)) right.add(action);
        }
        Action rightAction = right.isEmpty() ? null : primaryRightAction(right);
        List<Action> left = new ArrayList<>(actions);
        if (rightAction != null) left.remove(rightAction);

        FrameLayout leftSlot = new FrameLayout(getContext());
        leftSlot.setClipChildren(false);
        leftSlot.setClipToPadding(false);
        if (left.size() == 1) {
            Button directButton = button(left.get(0).label);
            NativeUiStyle.styleCommandButton(getContext(), directButton, true);
            directButton.setOnClickListener(view -> listener.onCommand(left.get(0).id));
            contextAnchor = directButton;
            leftSlot.addView(wrapCommandButton(directButton, true), buttonLayoutParams());
        } else if (left.size() > 0) {
            Button options = button(AppLocalization.text(getContext(), "Tùy chọn"));
            options.setContentDescription(AppLocalization.text(getContext(), "Tùy chọn")
                    + ", " + left.size() + " " + (AppLocalization.isEnglish(getContext())
                            ? "commands" : "lệnh"));
            NativeUiStyle.styleCommandButton(getContext(), options, true);
            options.setOnClickListener(view -> showMenu(options, left));
            contextAnchor = options;
            leftSlot.addView(wrapCommandButton(options, true), buttonLayoutParams());
        }
        contextActions.addAll(left);

        FrameLayout rightSlot = new FrameLayout(getContext());
        rightSlot.setClipChildren(false);
        rightSlot.setClipToPadding(false);
        if (rightAction != null) addButton(rightSlot, rightAction, false);

        row.addView(leftSlot, slotLayoutParams());
        View gap = new View(getContext());
        row.addView(gap, new LayoutParams(dp(10),
                dp(NativeUiStyle.COMMAND_BUTTON_HEIGHT_DP)));
        row.addView(rightSlot, slotLayoutParams());
        setVisibility(VISIBLE);
    }

    void setFrostedGlassEnabled(boolean enabled) {
        divider.setBackgroundColor(NativeUiStyle.dividerColor());
        setBackgroundColor(NativeUiStyle.backgroundColor(
                NativeUiStyle.GROUPED_BACKGROUND));
        setActions(new ArrayList<>(configuredActions));
    }

    private void addButton(FrameLayout slot, Action action, boolean prominent) {
        slot.addView(commandButton(action, prominent), buttonLayoutParams());
    }

    private View commandButton(Action action, boolean prominent) {
        Button button = button(action.label);
        NativeUiStyle.styleCommandButton(getContext(), button, prominent);
        button.setOnClickListener(view -> listener.onCommand(action.id));
        return wrapCommandButton(button, prominent);
    }

    private View wrapCommandButton(Button button, boolean prominent) {
        if (NativeUiStyle.isFrostedGlassEnabled()) {
            int radius = dp(NativeUiStyle.COMMAND_BUTTON_RADIUS_DP);
            FrameLayout surface = new FrameLayout(getContext());
            GradientDrawable mask = new GradientDrawable();
            mask.setColor(Color.TRANSPARENT);
            mask.setCornerRadius(radius);
            surface.setBackground(mask);
            surface.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
            surface.setClipToOutline(true);
            surface.addView(button, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            NavigationGlassEdgeView edge = new NavigationGlassEdgeView(getContext(),
                    NativeUiStyle.COMMAND_BUTTON_RADIUS_DP, false);
            edge.setClickable(false);
            edge.setFocusable(false);
            edge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            surface.addView(edge, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            return surface;
        }
        int blurRadius = dp(7);
        int yOffset = dp(2);
        int shadowInset = SoftShadowCardDrawable.paddingFor(blurRadius, yOffset);
        int cornerRadius = dp(NativeUiStyle.COMMAND_BUTTON_RADIUS_DP);
        int fillColor = prominent ? NativeUiStyle.ACCENT : SECONDARY_BUTTON_FACE;

        View shadow = new View(getContext());
        shadow.setBackground(new SoftShadowCardDrawable(
                fillColor, SoftShadowCardDrawable.DEFAULT_SHADOW_COLOR,
                cornerRadius, blurRadius, yOffset));
        shadow.setClickable(false);
        shadow.setFocusable(false);
        shadow.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        FrameLayout surface = new FrameLayout(getContext()) {
            @Override protected void onLayout(boolean changed, int left, int top,
                    int right, int bottom) {
                super.onLayout(changed, left, top, right, bottom);
                int width = right - left;
                int height = bottom - top;
                shadow.layout(-shadowInset, -shadowInset,
                        width + shadowInset, height + shadowInset);
            }
        };
        surface.setClipChildren(false);
        surface.setClipToPadding(false);
        surface.addView(shadow, new FrameLayout.LayoutParams(0, 0));

        GradientDrawable rippleMask = new GradientDrawable();
        rippleMask.setColor(Color.WHITE);
        rippleMask.setCornerRadius(cornerRadius);
        button.setBackground(new RippleDrawable(
                ColorStateList.valueOf(0x33B9C3FF), null, rippleMask));
        button.setElevation(0);
        button.setStateListAnimator(null);
        surface.addView(button, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));
        return surface;
    }

    public void setPopupDimHost(FrameLayout host, PopupDimListener listener) {
        popupDimHost = host;
        popupDimListener = listener;
    }

    private void showMenu(View anchor, List<Action> actions) {
        showMenu(anchor, actions, null);
    }

    public boolean showLongPressMenu(Runnable onDismiss) {
        if (contextAnchor == null || contextActions.isEmpty()) return false;
        showMenu(contextAnchor, contextActions, onDismiss);
        return true;
    }

    private void showMenu(View anchor, List<Action> actions, Runnable onDismiss) {
        int[] focus = {0};
        ListView menu = new ListView(getContext());
        if (NativeUiStyle.isFrostedGlassEnabled() && popupBlurTarget != null)
            menu.setBackgroundColor(Color.TRANSPARENT);
        else
            menu.setBackground(NativeUiStyle.commandMenuSurface(getContext()));
        menu.setClipToOutline(true);
        menu.setOutlineProvider(ViewOutlineProvider.BACKGROUND);
        menu.setPadding(dp(1), dp(1), dp(1), dp(1));
        menu.setDivider(new ColorDrawable(Color.TRANSPARENT));
        menu.setDividerHeight(0);
        menu.setSelector(new ColorDrawable(Color.TRANSPARENT));
        menu.setVerticalScrollBarEnabled(false);

        ArrayAdapter<Action> adapter = new ArrayAdapter<Action>(
                getContext(), android.R.layout.simple_list_item_1, actions) {
            @Override public View getView(int position, View recycled, android.view.ViewGroup parent) {
                TextView item = (TextView)super.getView(position, recycled, parent);
                item.setText(actions.get(position).label);
                item.setTextColor(NativeUiStyle.menuPrimaryText(getContext()));
                item.setTextSize(16);
                item.setSingleLine(true);
                item.setEllipsize(android.text.TextUtils.TruncateAt.END);
                item.setMinHeight(dp(NativeUiStyle.COMMAND_MENU_ROW_HEIGHT_DP));
                item.setPadding(dp(18), dp(10), dp(18), dp(10));
                item.setBackground(NativeUiStyle.commandMenuRow(getContext()));
                item.setSelected(position == focus[0]);
                return item;
            }
        };
        menu.setAdapter(adapter);
        menu.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onNothingSelected(AdapterView<?> parent) { }
            @Override public void onItemSelected(AdapterView<?> parent, View view,
                    int position, long id) {
                if (position >= 0 && focus[0] != position) {
                    focus[0] = position;
                    adapter.notifyDataSetChanged();
                }
            }
        });

        MenuGeometry geometry = menuGeometry(anchor, actions);
        int width = geometry.width;
        int height = geometry.height;
        NativeGlassPopupSurface glass = NativeUiStyle.isFrostedGlassEnabled()
                && popupBlurTarget != null
                ? new NativeGlassPopupSurface(getContext(), popupBlurTarget, menu,
                        NativeUiStyle.MENU_RADIUS_DP, true,
                        org.recompile.freej2me.lite.GlassEffectLevels.LEVEL_2, false) : null;
        PopupWindow popup = new PopupWindow(glass == null ? menu : glass,
                width, height, true);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setElevation(0);
        popup.setOutsideTouchable(true);
        popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);
        popup.setClippingEnabled(true);
        AppPopupDimLayer menuDim = popupDimHost == null ? null
                : new AppPopupDimLayer(getContext(), 0x94000000,
                        NativeUiStyle.MENU_RADIUS_DP);
        popup.setOnDismissListener(() -> {
            if (menuDim != null) {
                menuDim.detach();
                if (menuDim.getParent() instanceof ViewGroup)
                    ((ViewGroup) menuDim.getParent()).removeView(menuDim);
            }
            if (activeMenuDimLayer == menuDim) activeMenuDimLayer = null;
            if (popupDimListener != null)
                popupDimListener.onDimChanged(this, 0f);
            if (activeMenuPopup == popup) {
                activeMenuPopup = null;
                activeMenuAnchor = null;
                activeMenuActions = new ArrayList<>();
            }
            if (glass != null) glass.stopBlur();
            if (onDismiss != null) onDismiss.run();
        });
        activeMenuPopup = popup;
        activeMenuAnchor = anchor;
        activeMenuActions = new ArrayList<>(actions);
        menu.setSelection(0);
        if (menuDim != null) {
            menuDim.setOnClickListener(view -> popup.dismiss());
            popupDimHost.addView(menuDim, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            activeMenuDimLayer = menuDim;
        }
        // The divider sits halfway between the menu and button: each side
        // has a 12dp gap after the 48dp button is vertically centered.
        popup.showAsDropDown(anchor, geometry.horizontalOffset, geometry.verticalOffset);
        if (menuDim != null) menuDim.attach(popup, popupDimHost);
        if (popupDimListener != null)
            popupDimListener.onDimChanged(this, COMMAND_POPUP_DIM_AMOUNT);
        menu.requestFocus();
        menu.setSelection(0);
        menu.setOnItemClickListener((parent, view, position, id) -> {
            if (position < 0 || position >= actions.size()) return;
            Action selected = actions.get(position);
            popup.dismiss();
            listener.onCommand(selected.id);
        });
    }

    public void refreshForCurrentViewport() {
        PopupWindow popup = activeMenuPopup;
        View anchor = activeMenuAnchor;
        if (popup == null || !popup.isShowing() || anchor == null) return;
        if (!anchor.isShown()) {
            popup.dismiss();
            return;
        }
        MenuGeometry geometry = menuGeometry(anchor, activeMenuActions);
        popup.update(anchor, geometry.horizontalOffset, geometry.verticalOffset,
                geometry.width, geometry.height);
    }

    private MenuGeometry menuGeometry(View anchor, List<Action> actions) {
        Rect visibleFrame = new Rect();
        anchor.getWindowVisibleDisplayFrame(visibleFrame);
        int[] anchorLocation = new int[2];
        anchor.getLocationOnScreen(anchorLocation);
        int leftInset = Math.max(dp(8), anchorLocation[0] - visibleFrame.left);
        int width = NativeUiStyle.commandMenuWidth(
                getContext(), visibleFrame.width(), leftInset);
        int topInset = dp(NativeUiStyle.COMMAND_MENU_SCREEN_EDGE_INSET_DP);
        int menuGap = dp(NativeUiStyle.COMMAND_MENU_BUTTON_GAP_DP);
        int availableAbove = anchorLocation[1] - visibleFrame.top - menuGap - topInset;
        int height = NativeUiStyle.commandMenuHeight(
                getContext(), actions.size(), availableAbove);
        int horizontalOffset = visibleFrame.left + leftInset - anchorLocation[0];
        int verticalOffset = -height - anchor.getHeight() - menuGap;
        return new MenuGeometry(width, height, horizontalOffset, verticalOffset);
    }

    private Action primaryRightAction(List<Action> actions) {
        Action best = null;
        int bestRank = Integer.MAX_VALUE;
        for (Action action : actions) {
            int rank = negativeSoftKeyRank(action.type);
            if (best == null || rank < bestRank
                    || rank == bestRank && action.priority < best.priority) {
                best = action;
                bestRank = rank;
            }
        }
        return best;
    }

    private boolean isNegativeSoftKey(int type) {
        return negativeSoftKeyRank(type) >= 0;
    }

    private int negativeSoftKeyRank(int type) {
        switch (type) {
            case 3: return 0; // CANCEL
            case 2: return 1; // BACK
            case 6: return 2; // STOP
            case 7: return 3; // EXIT
            default: return -1;
        }
    }

    private FrameLayout.LayoutParams buttonLayoutParams() {
        return new FrameLayout.LayoutParams(-1,
                dp(NativeUiStyle.COMMAND_BUTTON_HEIGHT_DP), Gravity.CENTER);
    }

    private LayoutParams slotLayoutParams() {
        return new LayoutParams(0, dp(NativeUiStyle.COMMAND_BUTTON_HEIGHT_DP), 1);
    }

    private Button button(String label) {
        Button button = new Button(getContext());
        button.setText(label);
        return button;
    }

    private int dp(int value) {
        return NativeUiStyle.dp(getContext(), value);
    }
}
