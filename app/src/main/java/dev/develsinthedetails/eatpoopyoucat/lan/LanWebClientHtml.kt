package dev.develsinthedetails.eatpoopyoucat.lan

/**
 * Self-contained, 100% offline mobile-first HTML5 Canvas client served by [LanGameServer].
 * Friends on the same Wi-Fi/hotspot can scan the QR code and play in any mobile browser without installing the APK.
 */
object LanWebClientHtml {

    fun build(defaultChinese: Boolean): String {
        val defaultLang = if (defaultChinese) "zh" else "en"
        return """<!DOCTYPE html>
<html lang="$defaultLang">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no">
<title>${if (defaultChinese) "你画我写传话游戏 · 局域网联机" else "Eat Poop You Cat · LAN Party"}</title>
<style>
:root{--bg:#F5F6F8;--card:#FFFFFF;--ink:#181A20;--muted:#6B7280;--accent:#E5484D;--cta:#181A20;--accent-bg:#FDECEC;--border:#E5E8EE;--ok:#181A20;--ok-bg:#ECEEF2;}
*{box-sizing:border-box;-webkit-tap-highlight-color:transparent;}
body{margin:0;background:var(--bg);color:var(--ink);font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,"PingFang SC","Noto Sans CJK SC",sans-serif;line-height:1.45;}
.wrap{max-width:540px;margin:0 auto;padding:16px 16px 32px;}
.topbar{display:flex;align-items:center;justify-content:space-between;gap:8px;margin-bottom:14px;}
.title{font-size:19px;font-weight:800;margin:0;color:var(--ink);letter-spacing:-0.3px;}
.lang-btn{border:1px solid var(--border);background:var(--card);color:var(--ink);border-radius:999px;padding:6px 12px;font-size:13px;font-weight:600;cursor:pointer;}
.card{background:var(--card);border:1px solid var(--border);border-radius:18px;padding:16px;box-shadow:0 2px 10px rgba(15,23,42,0.04);margin-bottom:12px;}
.muted{color:var(--muted);font-size:13px;}
.badge{display:inline-flex;align-items:center;gap:6px;padding:5px 11px;border-radius:999px;background:var(--accent-bg);color:var(--accent);font-size:13px;font-weight:700;}
.badge.ok{background:var(--ok-bg);color:var(--ok);}
.row{display:flex;align-items:center;gap:8px;flex-wrap:wrap;}
.between{display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;}
input[type=text],textarea{width:100%;padding:12px 14px;border:1.5px solid var(--border);border-radius:12px;font-size:16px;font-family:inherit;background:#fff;color:var(--ink);outline:none;}
input[type=text]:focus,textarea:focus{border-color:var(--ink);}
textarea{min-height:92px;resize:vertical;}
button.primary{width:100%;padding:13px 16px;border:none;border-radius:14px;background:var(--cta);color:#fff;font-size:16px;font-weight:700;cursor:pointer;}
button.primary:disabled{opacity:0.45;cursor:not-allowed;}
button.tonal{padding:8px 13px;border:1px solid var(--border);border-radius:12px;background:#fff;color:var(--ink);font-size:14px;font-weight:600;cursor:pointer;}
button.tonal.active{background:var(--cta);color:#fff;border-color:var(--cta);}
.pill-list{display:flex;flex-wrap:wrap;gap:8px;margin-top:8px;}
.pill{padding:6px 12px;border-radius:999px;background:#ECEEF2;font-size:13.5px;font-weight:600;color:var(--ink);}
.prompt-box{background:#F5F6F8;border:1px solid var(--border);border-radius:14px;padding:12px 14px;margin-bottom:12px;}
.prompt-text{font-size:18px;font-weight:700;margin:4px 0 0;word-break:break-word;color:var(--ink);}
.canvas-shell{position:relative;width:100%;aspect-ratio:1/1;background:#fff;border:1.5px solid #D6DAE2;border-radius:14px;overflow:hidden;touch-action:none;user-select:none;-webkit-user-select:none;}
canvas{display:block;width:100%;height:100%;touch-action:none;}
.grid-overlay{position:absolute;inset:0;pointer-events:none;background-image:linear-gradient(to right,transparent 33.1%,rgba(107,114,128,0.22) 33.3%,transparent 33.6%,transparent 66.4%,rgba(107,114,128,0.22) 66.6%,transparent 66.9%),linear-gradient(to bottom,transparent 33.1%,rgba(107,114,128,0.22) 33.3%,transparent 33.6%,transparent 66.4%,rgba(107,114,128,0.22) 66.6%,transparent 66.9%);}
.swatches{display:flex;justify-content:space-between;gap:6px;margin:10px 0;}
.swatch{width:32px;height:32px;border-radius:50%;border:2px solid rgba(24,26,32,0.14);cursor:pointer;position:relative;flex-shrink:0;}
.swatch.selected{box-shadow:0 0 0 3px var(--card),0 0 0 5px var(--ink);transform:scale(1.08);}
.tools{display:flex;align-items:center;justify-content:space-between;gap:6px;flex-wrap:wrap;margin-bottom:10px;}
.chain-tabs{display:flex;gap:8px;overflow-x:auto;padding-bottom:6px;margin-bottom:10px;}
.chain-tab{white-space:nowrap;padding:8px 13px;border-radius:999px;border:1px solid var(--border);background:var(--card);font-weight:700;font-size:14px;cursor:pointer;color:var(--ink);}
.chain-tab.active{background:var(--cta);color:#fff;border-color:var(--cta);}
.story-step{border-top:1px solid var(--border);padding-top:12px;margin-top:12px;}
.story-step:first-child{border-top:none;padding-top:0;margin-top:0;}
.err{color:#c62828;font-size:13px;font-weight:600;margin:6px 0 0;}
.hidden{display:none!important;}
</style>
</head>
<body>
<div class="wrap">
  <div class="topbar">
    <h1 class="title" id="appTitle"></h1>
    <button class="lang-btn" id="langBtn" type="button"></button>
  </div>

  <div id="viewJoin" class="card">
    <p class="muted" id="joinDesc" style="margin-top:0;"></p>
    <label for="nameInput" id="nameLabel" style="display:block;font-weight:700;margin-bottom:6px;"></label>
    <input id="nameInput" type="text" maxlength="20" autocomplete="nickname">
    <div id="joinErr" class="err hidden"></div>
    <div style="height:12px;"></div>
    <button class="primary" id="joinBtn" type="button"></button>
  </div>

  <div id="viewLobby" class="card hidden">
    <div class="between">
      <span class="badge ok" id="lobbyStatus"></span>
      <span class="muted" id="myNameBadge"></span>
    </div>
    <h3 id="playersHeading" style="margin:14px 0 6px;"></h3>
    <div id="playerList" class="pill-list"></div>
    <p class="muted" id="lobbyHint" style="margin-bottom:0;margin-top:14px;"></p>
  </div>

  <div id="viewPlay" class="hidden">
    <div class="card" style="padding:12px 14px;">
      <div class="between">
        <span class="badge" id="roundBadge"></span>
        <span class="badge hidden" id="timerBadge"></span>
      </div>
    </div>

    <div id="viewWait" class="card hidden" style="text-align:center;padding:28px 18px;">
      <div style="font-size:36px;margin-bottom:8px;">✅</div>
      <h3 id="waitTitle" style="margin:0 0 6px;"></h3>
      <p class="muted" id="waitDesc" style="margin:0;"></p>
    </div>

    <div id="viewWrite" class="card hidden">
      <div id="prevDrawingWrap" class="hidden" style="margin-bottom:12px;">
        <div class="canvas-shell"><canvas id="prevCanvas" width="600" height="600"></canvas></div>
      </div>
      <div class="between" style="margin-bottom:8px;">
        <strong id="writePromptLabel"></strong>
        <button class="tonal hidden" id="diceBtn" type="button"></button>
      </div>
      <textarea id="sentenceInput" maxlength="160"></textarea>
      <div id="writeErr" class="err hidden"></div>
      <div style="height:12px;"></div>
      <button class="primary" id="submitWriteBtn" type="button"></button>
    </div>

    <div id="viewDraw" class="card hidden">
      <div class="prompt-box">
        <div class="muted" id="drawRuleHint"></div>
        <div class="prompt-text" id="drawPromptText"></div>
      </div>
      <div class="canvas-shell">
        <canvas id="drawCanvas" width="600" height="600"></canvas>
        <div id="gridOverlay" class="grid-overlay hidden"></div>
      </div>
      <div class="swatches" id="swatchBar"></div>
      <div class="tools">
        <div class="row">
          <button class="tonal active" id="toolPen" type="button"></button>
          <button class="tonal" id="toolErase" type="button"></button>
          <button class="tonal" id="sizeS" type="button">S</button>
          <button class="tonal active" id="sizeM" type="button">M</button>
          <button class="tonal" id="sizeL" type="button">L</button>
        </div>
        <div class="row">
          <button class="tonal" id="btnGrid" type="button">#</button>
          <button class="tonal" id="btnUndo" type="button"></button>
          <button class="tonal" id="btnClear" type="button"></button>
        </div>
      </div>
      <div id="drawErr" class="err hidden"></div>
      <button class="primary" id="submitDrawBtn" type="button"></button>
    </div>
  </div>

  <div id="viewFinished" class="hidden">
    <div class="card">
      <h2 id="finishedTitle" style="margin:0 0 6px;"></h2>
      <p class="muted" id="finishedSub" style="margin:0 0 12px;"></p>
      <div id="chainTabs" class="chain-tabs"></div>
      <div id="chainContent"></div>
    </div>
  </div>
</div>

<script>
(function(){
  const I18N = {
    zh: {
      appTitle: "你画我写 · 局域网联机",
      langBtn: "EN",
      joinDesc: "纯离线局域网同步玩，无需安装 App。",
      nameLabel: "输入你的玩家昵称",
      namePh: "例如：灵魂画手",
      joinBtn: "加入房间",
      nameErr: "请先输入昵称",
      connErr: "连接房主失败，请确认在同一 Wi-Fi / 热点",
      lobbyStatus: "已加入房间 · 等待房主开始",
      playersHeading: "房间玩家",
      hostTag: "房主",
      lobbyHint: "房主点击开始后，页面会自动进入第 1 轮！",
      roundFmt: (c, t, s, n) => "第 " + c + " / " + t + " 轮 · 已交 " + s + "/" + n + " 人",
      timerFmt: (s) => "剩余 " + s + " 秒",
      waitTitle: "本轮已提交！",
      waitDesc: (s, n) => "正在等待其他玩家完成（" + s + "/" + n + "）…",
      writeFirst: "第 1 轮：写一句有趣的开场白",
      writeGuess: "看图猜句子：写出你看到的内容",
      sentencePh: "在这里输入句子…",
      diceBtn: "🎲 随机灵感",
      submitBtn: "提交本轮",
      writeErr: "请至少写一点内容再提交",
      drawRule: "请只用画作表达，不要写文字或数字：",
      pen: "画笔",
      eraser: "橡皮",
      undo: "撤销",
      clear: "清空",
      drawErr: "请先画几笔再提交哦",
      finishedTitle: "🎉 联机对局全部完成！",
      finishedSub: "切换下方故事线，看看大家的传话有多离谱！",
      chainTab: (i, owner) => "故事 #" + (i + 1) + " · " + owner,
      turnLabel: (i, name) => "第 " + (i + 1) + " 轮 · " + name,
      prompts: [
        "一只戴高礼帽的猫正在给老鼠写信",
        "恐龙骑着滑板车去菜市场买西瓜",
        "宇航员在月球上支起一口火锅",
        "企鹅戴着墨镜在沙漠里晒日光浴",
        "大熊猫穿着西装在办公室打瞌睡",
        "青蛙举着荷叶在雨里等公交车",
        "柯基坐在扫地机器人上巡视客厅",
        "超人忘了带披风只好披着床单飞",
        "河马试图挤进一个迷你游泳圈",
        "大象踮着脚尖害怕踩到小蚂蚁"
      ]
    },
    en: {
      appTitle: "Eat Poop You Cat · LAN",
      langBtn: "中文",
      joinDesc: "100% offline local Wi-Fi multiplayer — no app install needed.",
      nameLabel: "Your Nickname",
      namePh: "e.g. SketchMaster",
      joinBtn: "Join Room",
      nameErr: "Please enter a nickname",
      connErr: "Cannot reach host. Check that you are on the same Wi-Fi/hotspot.",
      lobbyStatus: "Joined · Waiting for host",
      playersHeading: "Players in Room",
      hostTag: "Host",
      lobbyHint: "Your round will start automatically once the host starts the match.",
      roundFmt: (c, t, s, n) => "Round " + c + " / " + t + " · " + s + "/" + n + " done",
      timerFmt: (s) => s + "s left",
      waitTitle: "Submitted!",
      waitDesc: (s, n) => "Waiting for other players (" + s + "/" + n + ")…",
      writeFirst: "Round 1: Write a funny opening sentence",
      writeGuess: "Describe this drawing in one sentence",
      sentencePh: "Type your sentence here…",
      diceBtn: "🎲 Random Idea",
      submitBtn: "Submit Turn",
      writeErr: "Please enter a sentence first",
      drawRule: "Draw this without letters or numbers:",
      pen: "Pen",
      eraser: "Eraser",
      undo: "Undo",
      clear: "Clear",
      drawErr: "Draw a few strokes before submitting",
      finishedTitle: "🎉 All Rounds Complete!",
      finishedSub: "Switch chains below to enjoy every hilarious twist!",
      chainTab: (i, owner) => "Story #" + (i + 1) + " · " + owner,
      turnLabel: (i, name) => "Turn " + (i + 1) + " · " + name,
      prompts: [
        "A cat in a top hat writing a letter to a mouse",
        "A dinosaur riding a scooter to buy a watermelon",
        "An astronaut cooking hotpot on the moon",
        "A penguin in sunglasses sunbathing in the desert",
        "A panda in a business suit napping at a desk",
        "A frog holding a lily pad at a bus stop",
        "A corgi riding a robot vacuum like a chariot",
        "A superhero flying with a bedsheet instead of a cape",
        "A hippo squeezing into a tiny duck float",
        "An elephant tiptoeing past a tiny ant"
      ]
    }
  };

  let lang = "$defaultLang";
  const COLORS = [
    { hex: "#000000", argb: -16777216 },
    { hex: "#E53935", argb: -1754827 },
    { hex: "#FB8C00", argb: -291840 },
    { hex: "#F9A825", argb: -415707 },
    { hex: "#43A047", argb: -12345273 },
    { hex: "#1E88E5", argb: -14776091 },
    { hex: "#8E24AA", argb: -7461718 },
    { hex: "#795548", argb: -8825528 }
  ];

  const SIZES = { S: 6, M: 11, L: 20 };
  const CANVAS_RES = 600;

  let playerId = localStorage.getItem("epyc_lan_pid");
  if (!playerId) {
    playerId = "web-" + Math.random().toString(36).slice(2) + "-" + Date.now().toString(36);
    localStorage.setItem("epyc_lan_pid", playerId);
  }
  let playerName = localStorage.getItem("epyc_lan_name") || "";
  let joined = false;
  let lastState = null;
  let activeRoundKey = null;
  let selectedChainIdx = 0;
  let submitting = false;

  // Drawing state
  let strokes = [];
  let currentStroke = null;
  let isDrawing = false;
  let eraseMode = false;
  let selectedColorArgb = COLORS[0].argb;
  let brushSizeKey = "M";
  let showGrid = false;
  let autoSubmittedRound = -1;

  const $ = (id) => document.getElementById(id);

  function t() { return I18N[lang] || I18N.en; }

  function applyStaticLabels() {
    const tr = t();
    $("appTitle").textContent = tr.appTitle;
    $("langBtn").textContent = tr.langBtn;
    $("joinDesc").textContent = tr.joinDesc;
    $("nameLabel").textContent = tr.nameLabel;
    $("nameInput").placeholder = tr.namePh;
    $("joinBtn").textContent = tr.joinBtn;
    $("lobbyStatus").textContent = tr.lobbyStatus;
    $("playersHeading").textContent = tr.playersHeading;
    $("lobbyHint").textContent = tr.lobbyHint;
    $("diceBtn").textContent = tr.diceBtn;
    $("sentenceInput").placeholder = tr.sentencePh;
    $("submitWriteBtn").textContent = tr.submitBtn;
    $("drawRuleHint").textContent = tr.drawRule;
    $("toolPen").textContent = tr.pen;
    $("toolErase").textContent = tr.eraser;
    $("btnUndo").textContent = tr.undo;
    $("btnClear").textContent = tr.clear;
    $("submitDrawBtn").textContent = tr.submitBtn;
    $("finishedTitle").textContent = tr.finishedTitle;
    $("finishedSub").textContent = tr.finishedSub;
    if (lastState) renderState(lastState);
  }

  function argbToCss(argb, isErase) {
    if (isErase) return "#FFFFFF";
    if (!argb || argb === -16777216) return "#1B1B1F";
    return "#" + ((argb >>> 0) & 0xFFFFFF).toString(16).padStart(6, "0");
  }

  function renderLinesOnCanvas(canvas, lines) {
    const ctx = canvas.getContext("2d");
    const w = canvas.width;
    const h = canvas.height;
    ctx.fillStyle = "#FFFFFF";
    ctx.fillRect(0, 0, w, h);
    if (!lines || !lines.length) return;
    for (const line of lines) {
      const segs = line.lineSegments || [];
      if (!segs.length) continue;
      const props = line.properties || {};
      const res = line.resolution || { width: w, height: h };
      const sx = res.width > 0 ? w / res.width : 1;
      const sy = res.height > 0 ? h / res.height : 1;
      const strokeW = Math.max(1.5, (props.strokeWidth || 12) * Math.min(sx, sy));
      ctx.strokeStyle = argbToCss(props.color, props.eraseMode);
      ctx.fillStyle = ctx.strokeStyle;
      ctx.lineWidth = strokeW;
      ctx.lineCap = "round";
      ctx.lineJoin = "round";

      if (segs.length === 2 &&
          segs[0].start.xValue === segs[0].end.xValue &&
          segs[0].start.yValue === segs[0].end.yValue &&
          segs[0].start.xValue === segs[1].start.xValue &&
          segs[0].start.yValue === segs[1].start.yValue) {
        ctx.beginPath();
        ctx.arc(segs[0].start.xValue * sx, segs[0].start.yValue * sy, strokeW / 2, 0, Math.PI * 2);
        ctx.fill();
        continue;
      }

      ctx.beginPath();
      ctx.moveTo(segs[0].start.xValue * sx, segs[0].start.yValue * sy);
      for (const seg of segs) {
        const x1 = seg.start.xValue * sx;
        const y1 = seg.start.yValue * sy;
        const x2 = seg.end.xValue * sx;
        const y2 = seg.end.yValue * sy;
        if (x1 === x2 && y1 === y2) {
          ctx.lineTo(x1, y1);
        } else {
          ctx.quadraticCurveTo(x1, y1, (x1 + x2) / 2, (y1 + y2) / 2);
        }
      }
      ctx.stroke();
    }
  }

  function redrawMainCanvas() {
    const all = currentStroke ? strokes.concat([currentStroke]) : strokes;
    renderLinesOnCanvas($("drawCanvas"), all);
  }

  function initSwatches() {
    const bar = $("swatchBar");
    bar.innerHTML = "";
    COLORS.forEach((c) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "swatch" + (!eraseMode && selectedColorArgb === c.argb ? " selected" : "");
      btn.style.backgroundColor = c.hex;
      btn.onclick = () => {
        eraseMode = false;
        selectedColorArgb = c.argb;
        updateToolButtons();
      };
      bar.appendChild(btn);
    });
  }

  function updateToolButtons() {
    $("toolPen").classList.toggle("active", !eraseMode);
    $("toolErase").classList.toggle("active", eraseMode);
    $("sizeS").classList.toggle("active", brushSizeKey === "S");
    $("sizeM").classList.toggle("active", brushSizeKey === "M");
    $("sizeL").classList.toggle("active", brushSizeKey === "L");
    $("btnGrid").classList.toggle("active", showGrid);
    $("gridOverlay").classList.toggle("hidden", !showGrid);
    initSwatches();
  }

  function canvasPoint(ev) {
    const canvas = $("drawCanvas");
    const rect = canvas.getBoundingClientRect();
    const x = Math.max(0, Math.min(CANVAS_RES, ((ev.clientX - rect.left) / rect.width) * CANVAS_RES));
    const y = Math.max(0, Math.min(CANVAS_RES, ((ev.clientY - rect.top) / rect.height) * CANVAS_RES));
    return { xValue: x, yValue: y };
  }

  function bindCanvasEvents() {
    const canvas = $("drawCanvas");
    let lastPt = null;

    canvas.addEventListener("pointerdown", (ev) => {
      ev.preventDefault();
      canvas.setPointerCapture(ev.pointerId);
      isDrawing = true;
      const pt = canvasPoint(ev);
      lastPt = pt;
      const strokeWidth = eraseMode ? 28 : SIZES[brushSizeKey];
      currentStroke = {
        lineSegments: [{ start: pt, end: pt }],
        properties: { strokeWidth, color: selectedColorArgb, eraseMode },
        resolution: { width: CANVAS_RES, height: CANVAS_RES }
      };
      redrawMainCanvas();
    });

    canvas.addEventListener("pointermove", (ev) => {
      if (!isDrawing || !currentStroke) return;
      ev.preventDefault();
      const pt = canvasPoint(ev);
      const dx = pt.xValue - lastPt.xValue;
      const dy = pt.yValue - lastPt.yValue;
      if (dx * dx + dy * dy < 4) return;
      currentStroke.lineSegments.push({ start: lastPt, end: pt });
      lastPt = pt;
      redrawMainCanvas();
    });

    const endStroke = (ev) => {
      if (!isDrawing || !currentStroke) return;
      ev.preventDefault();
      const pt = canvasPoint(ev);
      currentStroke.lineSegments.push({ start: lastPt, end: pt });
      strokes.push(currentStroke);
      currentStroke = null;
      isDrawing = false;
      $("drawErr").classList.add("hidden");
      redrawMainCanvas();
    };
    canvas.addEventListener("pointerup", endStroke);
    canvas.addEventListener("pointercancel", endStroke);
  }

  function showOnly(id) {
    ["viewJoin", "viewLobby", "viewPlay", "viewFinished"].forEach((v) => {
      $(v).classList.toggle("hidden", v !== id);
    });
  }

  function renderFinished(chains) {
    const tr = t();
    const tabs = $("chainTabs");
    const content = $("chainContent");
    if (!chains || !chains.length) {
      tabs.innerHTML = "";
      content.innerHTML = "";
      return;
    }
    if (selectedChainIdx >= chains.length) selectedChainIdx = 0;
    tabs.innerHTML = "";
    chains.forEach((chain, idx) => {
      const btn = document.createElement("button");
      btn.type = "button";
      btn.className = "chain-tab" + (idx === selectedChainIdx ? " active" : "");
      btn.textContent = tr.chainTab(idx, chain.ownerName);
      btn.onclick = () => {
        selectedChainIdx = idx;
        renderFinished(chains);
      };
      tabs.appendChild(btn);
    });

    const chain = chains[selectedChainIdx];
    content.innerHTML = "";
    (chain.entries || []).forEach((entry, idx) => {
      const box = document.createElement("div");
      box.className = "story-step";
      const header = document.createElement("div");
      header.className = "muted";
      header.style.fontWeight = "700";
      header.style.marginBottom = "6px";
      header.textContent = tr.turnLabel(idx, entry.playerName);
      box.appendChild(header);

      if (entry.sentence) {
        const p = document.createElement("div");
        p.style.fontSize = "18px";
        p.style.fontWeight = "700";
        p.textContent = entry.sentence;
        box.appendChild(p);
      } else if (entry.lines) {
        const shell = document.createElement("div");
        shell.className = "canvas-shell";
        const cv = document.createElement("canvas");
        cv.width = 600;
        cv.height = 600;
        shell.appendChild(cv);
        box.appendChild(shell);
        renderLinesOnCanvas(cv, entry.lines);
      }
      content.appendChild(box);
    });
  }

  function renderState(state) {
    lastState = state;
    const tr = t();
    if (!joined) {
      showOnly("viewJoin");
      return;
    }
    if (state.phase === "LOBBY") {
      activeRoundKey = null;
      showOnly("viewLobby");
      $("myNameBadge").textContent = playerName;
      const list = $("playerList");
      list.innerHTML = "";
      (state.players || []).forEach((p) => {
        const span = document.createElement("span");
        span.className = "pill";
        span.textContent = p.name + (p.isHost ? " (" + tr.hostTag + ")" : "");
        list.appendChild(span);
      });
      return;
    }

    if (state.phase === "FINISHED") {
      activeRoundKey = null;
      showOnly("viewFinished");
      renderFinished(state.finishedChains || []);
      return;
    }

    // PLAYING
    showOnly("viewPlay");
    const submittedCount = (state.submittedPlayerIds || []).length;
    const totalPlayers = (state.players || []).length;
    $("roundBadge").textContent = tr.roundFmt(state.currentRound + 1, state.totalRounds, submittedCount, totalPlayers);

    const timerBadge = $("timerBadge");
    if (state.timeoutSeconds > 0) {
      timerBadge.classList.remove("hidden");
      timerBadge.textContent = tr.timerFmt(Math.max(0, state.remainingSeconds || 0));
    } else {
      timerBadge.classList.add("hidden");
    }

    const assign = state.myAssignment;
    if (!assign || assign.alreadySubmitted) {
      $("viewWait").classList.remove("hidden");
      $("viewWrite").classList.add("hidden");
      $("viewDraw").classList.add("hidden");
      $("waitTitle").textContent = tr.waitTitle;
      $("waitDesc").textContent = tr.waitDesc(submittedCount, totalPlayers);
      return;
    }

    $("viewWait").classList.add("hidden");
    const roundKey = state.currentRound + ":" + assign.chainIndex + ":" + assign.taskType;
    const isNewRound = roundKey !== activeRoundKey;
    if (isNewRound) {
      activeRoundKey = roundKey;
      $("writeErr").classList.add("hidden");
      $("drawErr").classList.add("hidden");
      if (assign.taskType === "WRITE") {
        $("sentenceInput").value = "";
      } else {
        strokes = [];
        currentStroke = null;
        redrawMainCanvas();
      }
    }

    if (assign.taskType === "WRITE") {
      $("viewWrite").classList.remove("hidden");
      $("viewDraw").classList.add("hidden");
      const hasPrevDrawing = assign.promptLines && assign.promptLines.length > 0;
      $("prevDrawingWrap").classList.toggle("hidden", !hasPrevDrawing);
      $("diceBtn").classList.toggle("hidden", hasPrevDrawing);
      $("writePromptLabel").textContent = hasPrevDrawing ? tr.writeGuess : tr.writeFirst;
      if (hasPrevDrawing && isNewRound) {
        renderLinesOnCanvas($("prevCanvas"), assign.promptLines);
      }
    } else {
      $("viewWrite").classList.add("hidden");
      $("viewDraw").classList.remove("hidden");
      $("drawPromptText").textContent = assign.promptSentence || "";
      if (isNewRound) redrawMainCanvas();
    }

    // Auto-submit if server timer reached 0 and content exists
    if (state.timeoutSeconds > 0 && (state.remainingSeconds || 0) <= 0 && autoSubmittedRound !== state.currentRound) {
      if (assign.taskType === "WRITE") {
        autoSubmittedRound = state.currentRound;
        let text = $("sentenceInput").value.trim();
        if (!text) {
          const pool = tr.prompts;
          text = pool[Math.floor(Math.random() * pool.length)];
          $("sentenceInput").value = text;
        }
        submitWrite(true);
      } else if (assign.taskType === "DRAW" && strokes.length > 0) {
        autoSubmittedRound = state.currentRound;
        submitDraw(true);
      }
    }
  }

  async function joinRoom() {
    const name = $("nameInput").value.trim();
    if (!name) {
      $("joinErr").textContent = t().nameErr;
      $("joinErr").classList.remove("hidden");
      return;
    }
    $("joinErr").classList.add("hidden");
    $("joinBtn").disabled = true;
    try {
      const res = await fetch("/api/join", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ playerId, name })
      });
      const data = await res.json();
      if (!data.ok || !data.status) throw new Error(data.error || "join failed");
      playerName = name;
      localStorage.setItem("epyc_lan_name", name);
      joined = true;
      renderState(data.status);
    } catch (e) {
      $("joinErr").textContent = t().connErr;
      $("joinErr").classList.remove("hidden");
    } finally {
      $("joinBtn").disabled = false;
    }
  }

  async function submitWrite(force) {
    if (submitting || !lastState) return;
    const text = $("sentenceInput").value.trim();
    if (!text && !force) {
      $("writeErr").textContent = t().writeErr;
      $("writeErr").classList.remove("hidden");
      return;
    }
    submitting = true;
    $("submitWriteBtn").disabled = true;
    try {
      const res = await fetch("/api/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ playerId, round: lastState.currentRound, sentence: text })
      });
      const data = await res.json();
      if (data.ok && data.status) renderState(data.status);
    } finally {
      submitting = false;
      $("submitWriteBtn").disabled = false;
    }
  }

  async function submitDraw(force) {
    if (submitting || !lastState) return;
    if (!strokes.length && !force) {
      $("drawErr").textContent = t().drawErr;
      $("drawErr").classList.remove("hidden");
      return;
    }
    submitting = true;
    $("submitDrawBtn").disabled = true;
    try {
      const res = await fetch("/api/submit", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ playerId, round: lastState.currentRound, lines: strokes })
      });
      const data = await res.json();
      if (data.ok && data.status) renderState(data.status);
    } finally {
      submitting = false;
      $("submitDrawBtn").disabled = false;
    }
  }

  async function pollState() {
    if (!joined) return;
    try {
      const res = await fetch("/api/state?playerId=" + encodeURIComponent(playerId));
      if (!res.ok) return;
      const state = await res.json();
      renderState(state);
    } catch (_) {}
  }

  // Wire UI
  $("nameInput").value = playerName;
  $("langBtn").onclick = () => { lang = lang === "zh" ? "en" : "zh"; applyStaticLabels(); };
  $("joinBtn").onclick = joinRoom;
  $("nameInput").addEventListener("keydown", (e) => { if (e.key === "Enter") joinRoom(); });
  $("diceBtn").onclick = () => {
    const pool = t().prompts;
    $("sentenceInput").value = pool[Math.floor(Math.random() * pool.length)];
    $("writeErr").classList.add("hidden");
  };
  $("submitWriteBtn").onclick = () => submitWrite(false);
  $("submitDrawBtn").onclick = () => submitDraw(false);
  $("toolPen").onclick = () => { eraseMode = false; updateToolButtons(); };
  $("toolErase").onclick = () => { eraseMode = true; updateToolButtons(); };
  $("sizeS").onclick = () => { eraseMode = false; brushSizeKey = "S"; updateToolButtons(); };
  $("sizeM").onclick = () => { eraseMode = false; brushSizeKey = "M"; updateToolButtons(); };
  $("sizeL").onclick = () => { eraseMode = false; brushSizeKey = "L"; updateToolButtons(); };
  $("btnGrid").onclick = () => { showGrid = !showGrid; updateToolButtons(); };
  $("btnUndo").onclick = () => { strokes.pop(); redrawMainCanvas(); };
  $("btnClear").onclick = () => { strokes = []; redrawMainCanvas(); };

  bindCanvasEvents();
  updateToolButtons();
  applyStaticLabels();
  setInterval(pollState, 1200);
})();
</script>
</body>
</html>"""
    }
}
