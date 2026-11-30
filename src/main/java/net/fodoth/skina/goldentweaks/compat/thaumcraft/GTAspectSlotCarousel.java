package net.fodoth.skina.goldentweaks.compat.thaumcraft;

import net.minecraft.Util;

import java.util.HashMap;
import java.util.Map;

/**
 * 配方页面上要素槽位的轮播。
 *
 * <p>JEI 的槽位在配方页构建时定位一次，之后位置固定，所以轮播不能靠移动槽位实现。这里换个
 * 办法：把行号写进槽位名（{@link #slotName}），渲染时按名字反推行号，不在当前窗口内的行把
 * 槽位设为不可见——{@code TMRVSlotWidget} 在不可见时既不绘制，{@code getBounds} 也返回空，
 * 于是画不出来、也接不到鼠标。</p>
 *
 * <p>两种页面各有一套语义，槽位名的模式段区分：</p>
 * <ul>
 *   <li><b>行窗口</b>（注魔、奥术，模式 {@code r}）：一次显示 {@link #VISIBLE_ROWS} 行，
 *       行数更多的往下滚。</li>
 *   <li><b>整页</b>（坩埚，模式 {@code p}）：一次显示一页。所有页的槽位都注册进去、
 *       坐标彼此重叠，渲染时只让当前页那批可见。</li>
 * </ul>
 *
 * <p>坩埚必须整页翻动而不能按行滚：它的版式是 3 / 3 / 2，三行已经占满坩埚图形，再按行窗口
 * 滚会把「本页末两行」和「下一页首行」混着显示——8 个要素恰好一页却仍在 1+2 与 2+3 之间
 * 来回跳，就是因为页划对了、可见性却按行判的。</p>
 */
public final class GTAspectSlotCarousel {

    /** 槽位名的前缀，渲染层据此认出本模组标记过的要素槽位。 */
    public static final String SLOT_PREFIX = "gt$aspect/";

    /** 行窗口模式下一次显示几行。 */
    public static final int VISIBLE_ROWS = 2;

    /** 轮播间隔，毫秒。 */
    private static final long INTERVAL_MS = 2000L;

    /** 一份内容自己的游标。 */
    private static final class Cursor {
        int index;
        long changedAt = Util.getMillis();
    }

    private static final Map<String, Cursor> CURSORS = new HashMap<>();

    private GTAspectSlotCarousel() {
    }

    /**
     * 行窗口模式的槽位名，形如 {@code gt$aspect/r/<key>/<行>/<总行数>}。
     *
     * <p>key 也编进名字里：渲染层要靠它找回同一个游标，否则两个行数相同的页面会共用计时，
     * 滚动节奏互相干扰。</p>
     */
    public static String rowSlot(String key, int row, int rows) {
        return SLOT_PREFIX + "r/" + key + '/' + row + '/' + rows;
    }

    /** 整页模式的槽位名，形如 {@code gt$aspect/p/<key>/<页>/<总页数>}。 */
    public static String pageSlot(String key, int page, int pages) {
        return SLOT_PREFIX + "p/" + key + '/' + page + '/' + pages;
    }

    /**
     * 这个槽位此刻是否可见。
     *
     * <p>每帧、每个槽位都会调一次，所以只做字符串解析和整数比较，不建临时对象。
     * 不是本模组标记的槽位（名字对不上格式）一律视为可见，免得误伤别的模组的槽位。</p>
     */
    public static boolean visible(String name) {
        if (name == null || !name.startsWith(SLOT_PREFIX)) {
            return true;
        }
        String rest = name.substring(SLOT_PREFIX.length());
        // 模式段决定后面怎么读：r 是「行/总行数」，p 是「页/总页数」。
        boolean rowsMode = rest.startsWith("r/");
        boolean pagesMode = rest.startsWith("p/");
        if (!rowsMode && !pagesMode) {
            return true;
        }
        String[] parts = rest.substring(2).split("/");
        if (parts.length < 3) {
            return true;
        }
        String key = parts[0];
        int index;
        int total;
        try {
            index = Integer.parseInt(parts[parts.length - 2]);
            total = Integer.parseInt(parts[parts.length - 1]);
        } catch (NumberFormatException malformed) {
            return true;
        }
        if (total <= 0 || index < 0) {
            return true;
        }
        return pagesMode ? index == page(key, total) : rowVisible(key, index, total);
    }

    /**
     * 行窗口模式下，当前该从第几行开始显示。
     *
     * <p>行数不超过窗口高度时恒为 0，也就是不滚动。</p>
     *
     * @param key  这份内容的身份，用来分开计时
     * @param rows 总行数
     */
    public static int windowStart(String key, int rows) {
        if (rows <= VISIBLE_ROWS) {
            return 0;
        }
        return advance(key + "/rows", rows - VISIBLE_ROWS + 1);
    }

    /** 该行此刻是否落在行窗口内。 */
    public static boolean rowVisible(String key, int row, int rows) {
        int start = windowStart(key, rows);
        return row >= start && row < start + VISIBLE_ROWS;
    }

    /**
     * 整页模式下，当前显示第几页。
     *
     * @param key   这份内容的身份，用来分开计时
     * @param pages 总页数；1 或更少时不翻页
     */
    public static int page(String key, int pages) {
        if (pages <= 1) {
            return 0;
        }
        return advance(key + "/pages", pages);
    }

    /** 按固定间隔把某个游标推进一步，返回 {@code 0..span-1}。 */
    private static int advance(String key, int span) {
        Cursor cursor;
        synchronized (CURSORS) {
            cursor = CURSORS.computeIfAbsent(key, ignored -> new Cursor());
        }
        synchronized (cursor) {
            long now = Util.getMillis();
            if (now - cursor.changedAt >= INTERVAL_MS) {
                cursor.changedAt = now;
                cursor.index = (cursor.index + 1) % span;
            }
            return cursor.index % span;
        }
    }
}
