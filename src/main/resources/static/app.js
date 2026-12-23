"use strict";

const dashboard = document.querySelector("#dashboard");
const filters = document.querySelector("#filters");
const errorBox = document.querySelector("#error");
const loading = document.querySelector("#loading");
const date = document.querySelector("#date");
const numbers = new Intl.NumberFormat("ru-RU");
const states = {
    OPERATING: "#007c74", REPAIR: "#be4934", STANDBY: "#a2660c",
    MAINTENANCE: "#3866a2", EMERGENCY: "#92294a", CONSERVATION: "#607587"
};
const palette = ["#007c74", "#3979ac", "#dd9035", "#785bab", "#be4934"];
const charts = new Set();
let pending;

function element(tag, text, className) {
    const node = document.createElement(tag);
    if (text != null) node.textContent = text;
    if (className) node.className = className;
    return node;
}

function metric(panel, data) {
    const value = data.value == null ? "—" : numbers.format(data.value);
    const line = element("p", data.label || value);
    if (data.unit === "m" && data.value != null) {
        line.append(element("small", data.label ? "  ·  " + value + " м" : " м"));
    }
    panel.append(line);
}

function stageCounts(panel, data) {
    for (const item of data.items) {
        const line = element("p", item.label);
        line.append(element("b", item.count));
        panel.append(line);
    }
}

function siteLabel(site) {
    if (site.baseName) return site.baseName;
    return site.fieldName + " · куст " + site.padNumber + (site.wellNumber ? " · скв. " + site.wellNumber : "");
}

function position(row) {
    if (!row.movement) return siteLabel(row.location);
    const {from, to} = row.movement;
    if (from.padId === to.padId) return siteLabel(from) + " → " + to.wellNumber;
    if (from.fieldId === to.fieldId) {
        return siteLabel(from) + " → куст " + to.padNumber + (to.wellNumber ? " · скв. " + to.wellNumber : "");
    }
    return siteLabel(from) + " → " + siteLabel(to);
}

function rigTable(panel, data, options) {
    if (!data.rows.length) {
        panel.append(element("p", "Установки не найдены", "empty"));
        return;
    }
    const label = (key, code) => options[key].find(item => item.value === code)?.label || code;
    const scroll = element("div", null, "scroll");
    scroll.tabIndex = 0;
    const table = element("table");
    const head = table.createTHead().insertRow();
    for (const title of ["БУ", "Этап работ", "Состояние", "Дислокация", "Июнь, м", "С начала года, м"]) {
        head.append(element("th", title));
    }
    const body = table.createTBody();
    for (const row of data.rows) {
        const tr = body.insertRow();
        const state = element("span", label("state", row.state), "state");
        state.style.setProperty("--tone", states[row.state]);
        tr.insertCell().textContent = row.name;
        tr.insertCell().textContent = label("stage", row.stage);
        tr.insertCell().append(state);
        tr.insertCell().textContent = position(row);
        tr.insertCell().textContent = numbers.format(row.month);
        tr.insertCell().textContent = numbers.format(row.yearToDate);
    }
    scroll.append(table);
    panel.append(scroll);
}

function plot(parent, option, description) {
    const node = element("div", null, "plot");
    node.setAttribute("role", "img");
    node.setAttribute("aria-label", description);
    parent.append(node);
    const chart = echarts.init(node, null, {renderer: "svg"});
    charts.add(chart);
    chart.setOption({
        animation: false,
        tooltip: {renderMode: "richText", confine: true},
        ...option
    });
}

function bar(panel, data) {
    if (!data.values.length) return panel.append(element("p", "Нет данных", "empty"));
    const [year, month] = data.startMonth.split("-").map(Number);
    const months = data.values.map((_, i) => new Date(year, month - 1 + i, 1));
    const labels = months.map(d => d.toLocaleDateString("ru-RU", {month: "short"}).replace(".", "")
            + " " + String(d.getFullYear()).slice(2));
    plot(panel, {
        grid: {left: 50, right: 8, top: 28, bottom: 34},
        xAxis: {type: "category", data: labels, axisTick: {show: false}, axisLine: {show: false},
            axisLabel: {color: "#53697b", hideOverlap: true}},
        yAxis: {type: "value", splitNumber: 4, splitLine: {lineStyle: {color: "#e5ebf0"}},
            axisLabel: {color: "#53697b", formatter: v => numbers.format(v)}},
        series: [{type: "bar", name: "Проходка, м", barMaxWidth: 40, itemStyle: {borderRadius: [4, 4, 0, 0]},
            data: data.values.map((v, i) => ({
                value: v, itemStyle: {color: i === data.values.length - 1 ? "#007c74" : "#86b9c8"}
            }))}]
    }, labels.map((label, i) => label + " — " + data.values[i] + " м").join(", "));
}

function donut(panel, data) {
    if (!data.items.length) return panel.append(element("p", "Нет данных", "empty"));
    const body = element("div", null, "chart-body");
    const legend = element("ul", null, "legend");
    const segments = data.items.map((item, index) => {
        const color = states[item.code] || palette[index];
        const line = element("li");
        const dot = element("i");
        dot.style.backgroundColor = color;
        line.append(dot, element("span", item.label),
                element("b", numbers.format(item.value) + (data.unit === "%" ? " %" : "")));
        legend.append(line);
        return {name: item.label, value: item.value, itemStyle: {color}};
    });
    panel.append(body);
    body.append(legend);
    plot(body, {series: [{type: "pie", radius: ["62%", "86%"], label: {show: false},
        itemStyle: {borderColor: "white", borderWidth: 2}, data: segments}]}, panel.querySelector("h2").textContent);
}

const renderers = new Map(Object.entries({metric, stage_counts: stageCounts, rig_table: rigTable, bar, donut}));

function clearDashboard() {
    for (const chart of charts) chart.dispose();
    charts.clear();
    dashboard.replaceChildren();
}

function render(result) {
    clearDashboard();
    date.dateTime = result.asOf;
    date.textContent = "На " + new Date(result.asOf + "T00:00:00").toLocaleDateString("ru-RU", {
        day: "numeric", month: "long", year: "numeric"
    });
    for (const select of filters.querySelectorAll("select")) {
        select.replaceChildren(new Option("Все", ""));
        for (const {value, label} of result.filterOptions[select.name]) select.add(new Option(label, value));
        select.value = result.filters[select.name] || "";
    }
    filters.hidden = false;
    for (const widget of result.widgets) {
        const draw = renderers.get(widget.type);
        if (!draw) continue;
        const panel = element("section", null, widget.type);
        panel.id = widget.id;
        const {x, y, w, h} = widget.layout;
        panel.style.setProperty("--start", x + 1);
        panel.style.setProperty("--row", y + 1);
        panel.style.setProperty("--width", w);
        panel.style.setProperty("--height", h);
        panel.append(element("h2", widget.title));
        dashboard.append(panel);
        draw(panel, widget.data, result.filterOptions);
    }
    for (const chart of charts) chart.resize();
}

async function loadFleet() {
    pending?.abort();
    const request = new AbortController();
    pending = request;
    const url = new URL("./api/v1/dashboards/fleet", document.baseURI);
    for (const [key, value] of new FormData(filters)) {
        if (value) url.searchParams.set(key, value);
    }
    loading.hidden = false;
    errorBox.hidden = true;
    dashboard.hidden = true;
    try {
        const response = await fetch(url, {signal: request.signal});
        if (!response.ok) throw new Error("HTTP " + response.status);
        const result = await response.json();
        if (request.signal.aborted) return;
        dashboard.hidden = false;
        render(result);
    } catch (error) {
        if (request.signal.aborted) return;
        clearDashboard();
        errorBox.hidden = false;
        console.error(error);
    } finally {
        if (pending === request) loading.hidden = true;
    }
}

filters.addEventListener("change", loadFleet);
filters.addEventListener("reset", event => {
    event.preventDefault();
    for (const select of filters.querySelectorAll("select")) select.value = "";
    loadFleet();
});
document.querySelector("#retry").addEventListener("click", loadFleet);
window.addEventListener("resize", () => {
    for (const chart of charts) chart.resize();
});
loadFleet();
