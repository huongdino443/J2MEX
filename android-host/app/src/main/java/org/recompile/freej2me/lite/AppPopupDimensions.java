package org.recompile.freej2me.lite;

/**
 * Shared dp dimensions for app-owned popup and dialog surfaces.
 *
 * Keep action placement semantic rather than uniform: information popups use
 * one end-aligned Close action, confirmations keep Cancel and the primary action
 * paired, and selection popups keep their own list/footer structure.
 */
final class AppPopupDimensions {
    static final int GRID_DP = 4;

    static final int SPACE_1_DP = 4;
    static final int SPACE_2_DP = 8;
    static final int SPACE_3_DP = 12;
    static final int SPACE_4_DP = 16;
    static final int SPACE_5_DP = 20;
    static final int SPACE_6_DP = 24;
    static final int SPACE_8_DP = 32;

    static final int PANEL_HORIZONTAL_PADDING_DP = SPACE_5_DP;
    static final int PANEL_TOP_PADDING_DP = SPACE_5_DP;
    static final int PANEL_BOTTOM_PADDING_DP = SPACE_4_DP;
    static final int INFO_PANEL_TOP_PADDING_DP = 18;
    static final int INFO_PANEL_BOTTOM_PADDING_DP = SPACE_4_DP;
    static final int UPDATE_PANEL_TOP_PADDING_DP = 18;
    static final int UPDATE_PANEL_BOTTOM_PADDING_DP = 12;
    static final int CONTENT_POPUP_TOP_PADDING_DP = 18;
    static final int CONTENT_POPUP_BOTTOM_PADDING_DP = SPACE_4_DP;
    static final int CONTENT_POPUP_BODY_TOP_GAP_DP = SPACE_3_DP;
    static final int SCROLL_CUE_FOOTER_SEAM_RAISE_DP = 4;
    static final int PANEL_CORNER_RADIUS_DP = SPACE_6_DP;
    static final int UPDATE_PANEL_CORNER_RADIUS_DP = 20;
    static final int PANEL_ELEVATION_DP = 8;
    static final int POPUP_ELEVATION_DP = 10;

    static final int MAX_POPUP_WIDTH_DP = 400;
    static final int MIN_POPUP_WIDTH_DP = 260;
    static final int SCREEN_EDGE_GUTTER_DP = SPACE_4_DP;
    static final int MAX_SCROLL_CONTENT_HEIGHT_DP = 360;
    static final int ABOUT_PORTRAIT_SCROLL_CAP_DP = 408;
    static final int MODAL_VERTICAL_EDGE_CLEARANCE_DP = 24;
    static final int LANDSCAPE_MODAL_VERTICAL_EDGE_CLEARANCE_DP = 8;
    static final int PICKER_MODAL_VERTICAL_EDGE_CLEARANCE_DP = 24;
    static final int SETTINGS_PICKER_FIXED_CHROME_DP = 120;
    static final int SETTINGS_TITLE_ONLY_FIXED_CHROME_DP = 72;
    static final int UPDATE_POPUP_FIXED_CHROME_DP = 124;

    static final int STANDARD_ACTION_MIN_HEIGHT_DP = 48;
    static final int FOOTER_HEIGHT_DP = STANDARD_ACTION_MIN_HEIGHT_DP;
    static final int FOOTER_TOP_GAP_DP = 6;
    static final int FOOTER_EDGE_CLEARANCE_DP = SPACE_4_DP;
    static final int FOOTER_ACTION_GAP_DP = 10;
    static final int COMPACT_CLOSE_MIN_HEIGHT_DP = FOOTER_HEIGHT_DP;
    static final int CONTENT_POPUP_FOOTER_HEIGHT_DP = FOOTER_HEIGHT_DP;
    static final int CONTENT_POPUP_FOOTER_GAP_DP = FOOTER_TOP_GAP_DP;
    static final int UPDATE_RESULT_FOOTER_GAP_DP = FOOTER_TOP_GAP_DP;
    static final int CHOICE_ROW_HEIGHT_DP = 52;
    static final int MORE_OPTION_ROW_HEIGHT_DP = 54;
    static final int LIST_ITEM_MIN_HEIGHT_DP = 56;
    static final int ACTION_HORIZONTAL_PADDING_DP = SPACE_4_DP;
    static final int INFO_CLOSE_OPTICAL_OFFSET_DP = SPACE_1_DP;
    static final int SECTION_GAP_DP = SPACE_3_DP;
    static final int FOOTER_GAP_DP = FOOTER_TOP_GAP_DP;
    static final int RUNTIME_PAIRED_ACTION_GAP_DP = 10;
    static final int RUNTIME_COMPACT_ACTION_GAP_DP = FOOTER_ACTION_GAP_DP;
    static final int RUNTIME_FOOTER_CLEARANCE_DP = FOOTER_EDGE_CLEARANCE_DP;
    static final int RUNTIME_FOOTER_TOP_GAP_DP = FOOTER_TOP_GAP_DP;
    static final int POPUP_TITLE_TEXT_SIZE_SP = 18;
    static final int POPUP_DESCRIPTION_TEXT_SIZE_SP = 15;
    static final int POPUP_DESCRIPTION_LINE_SPACING_DP = 2;
    static final int POPUP_TITLE_DESCRIPTION_GAP_DP = SECTION_GAP_DP;

    static final int PORTRAIT_DIALOG_SIDE_MARGIN_DP = 36;
    static final int LANDSCAPE_DIALOG_SIDE_MARGIN_DP = 20;
    static final int RUNTIME_DIALOG_SIDE_MARGIN_DP = 28;
    static final int RUNTIME_DIALOG_VERTICAL_EDGE_CLEARANCE_DP = 24;
    static final int COMPACT_DIALOG_SIDE_MARGIN_DP = 40;
    static final int COMPACT_DIALOG_MAX_WIDTH_DP = 480;
    static final int WIDE_DIALOG_MAX_WIDTH_DP = 520;

    private AppPopupDimensions() {}
}
