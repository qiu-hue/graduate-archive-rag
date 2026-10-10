<template>
  <section :style="s.left">
    <div :style="s.brand">
      <div :style="s.logo">G</div>
      <div>
        <div :style="s.brandTitle">{{ systemName }}</div>
        <div :style="s.brandSub">{{ platformName }}</div>
      </div>
    </div>

    <div :style="s.illustration" aria-hidden="true">
      <div :style="s.floor"></div>
      <div :style="[s.circle, s.circleOne]"></div>
      <div :style="[s.circle, s.circleTwo]"></div>

      <div :style="s.board">
        <div :style="s.boardTop"></div>
        <div :style="s.boardLineA"></div>
        <div :style="s.boardLineB"></div>
        <div :style="s.boardLineC"></div>
      </div>

      <div :style="s.table">
        <div :style="s.paperA"></div>
        <div :style="s.paperB"></div>
        <div :style="s.paperC"></div>
        <div :style="s.laptop"></div>
      </div>

      <div :style="s.person">
        <div :style="s.personHead"></div>
        <div :style="s.personBody"></div>
        <div :style="s.personArm"></div>
        <div :style="s.personLegA"></div>
        <div :style="s.personLegB"></div>
      </div>

      <div :style="[s.card, s.cardA]"></div>
      <div :style="[s.card, s.cardB]"></div>
      <div :style="[s.dot, s.dotA]"></div>
      <div :style="[s.dot, s.dotB]"></div>
    </div>

    <div :style="s.leftText">
      <h1 :style="s.leftTitle">{{ heroTitle }}</h1>
      <p :style="s.leftDesc">{{ heroDesc }}</p>
    </div>
  </section>
</template>

<script setup>
defineProps({
  systemName: { type: String, default: '毕业生档案管理系统' },
  platformName: { type: String, default: '教务 · 档案一体化平台' },
  heroTitle: { type: String, default: '毕业生档案业务一站式管理' },
  heroDesc: {
    type: String,
    default: '围绕材料收集、审核流转、调档跟踪和数据分析，构建清晰、可追溯的毕业生档案工作台。'
  }
})

const s = {
  left: {
    position: 'relative',
    minHeight: '610px',
    padding: '32px 46px 42px',
    display: 'flex',
    flexDirection: 'column',
    background: 'linear-gradient(180deg, #ffffff 0%, #eef2ff 48%, #dfe4ff 100%)',
    boxSizing: 'border-box'
  },
  brand: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
    position: 'relative',
    zIndex: 2
  },
  logo: {
    width: '38px',
    height: '38px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: '4px',
    background: '#e04943',
    color: '#ffffff',
    fontWeight: 800,
    fontSize: '18px',
    boxShadow: '0 8px 18px rgba(224, 73, 67, 0.24)'
  },
  brandTitle: { fontSize: '15px', fontWeight: 800, color: '#30405f' },
  brandSub: { marginTop: '4px', fontSize: '12px', color: '#7787a4' },
  illustration: {
    position: 'relative',
    flex: 1,
    width: '470px',
    maxWidth: '100%',
    minHeight: '360px',
    margin: '22px auto 8px'
  },
  floor: {
    position: 'absolute',
    left: '50%',
    bottom: '38px',
    width: '390px',
    height: '210px',
    transform: 'translateX(-50%) rotate(-8deg)',
    borderRadius: '50%',
    background: 'linear-gradient(135deg, rgba(193, 214, 255, 0.92), rgba(236, 240, 255, 0.75))'
  },
  circle: {
    position: 'absolute',
    borderRadius: '50%',
    border: '2px solid rgba(67, 122, 239, 0.16)'
  },
  circleOne: { left: '46px', top: '80px', width: '72px', height: '72px' },
  circleTwo: { right: '58px', top: '52px', width: '46px', height: '46px' },
  board: {
    position: 'absolute',
    left: '50px',
    top: '70px',
    width: '94px',
    height: '112px',
    borderRadius: '8px',
    background: '#ffffff',
    boxShadow: '0 18px 36px rgba(61, 99, 178, 0.15)',
    transform: 'rotate(-10deg)'
  },
  boardTop: { position: 'absolute', left: '16px', top: '16px', width: '42px', height: '10px', borderRadius: '10px', background: '#2f73ff' },
  boardLineA: { position: 'absolute', left: '16px', top: '42px', width: '62px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  boardLineB: { position: 'absolute', left: '16px', top: '60px', width: '52px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  boardLineC: { position: 'absolute', left: '16px', top: '78px', width: '44px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  table: {
    position: 'absolute',
    left: '120px',
    bottom: '118px',
    width: '230px',
    height: '126px',
    transform: 'rotate(-18deg) skewY(9deg)',
    borderRadius: '12px',
    background: 'linear-gradient(135deg, #2f73ff 0%, #75a2ff 100%)',
    boxShadow: '0 28px 40px rgba(53, 103, 214, 0.23)'
  },
  paperA: { position: 'absolute', left: '32px', top: '26px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  paperB: { position: 'absolute', left: '92px', top: '42px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  paperC: { position: 'absolute', right: '28px', bottom: '24px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  laptop: { position: 'absolute', left: '74px', top: '-36px', width: '76px', height: '52px', borderRadius: '5px', background: 'linear-gradient(135deg, #ffffff, #c9dbff)', boxShadow: '0 10px 20px rgba(52, 91, 178, 0.16)' },
  person: { position: 'absolute', right: '58px', bottom: '120px', width: '98px', height: '210px' },
  personHead: { position: 'absolute', left: '34px', top: '2px', width: '34px', height: '34px', borderRadius: '50%', background: '#ffbd86' },
  personBody: { position: 'absolute', left: '27px', top: '40px', width: '44px', height: '84px', borderRadius: '18px 18px 8px 8px', background: 'linear-gradient(180deg, #2d6cf6, #1b55c9)' },
  personArm: { position: 'absolute', left: '12px', top: '61px', width: '64px', height: '13px', borderRadius: '99px', transform: 'rotate(-26deg)', background: '#ffbd86' },
  personLegA: { position: 'absolute', left: '32px', top: '118px', width: '14px', height: '86px', borderRadius: '99px', transform: 'rotate(12deg)', background: '#24406f' },
  personLegB: { position: 'absolute', left: '57px', top: '118px', width: '14px', height: '86px', borderRadius: '99px', transform: 'rotate(-18deg)', background: '#24406f' },
  card: {
    position: 'absolute',
    width: '54px',
    height: '42px',
    borderRadius: '6px',
    background: '#ffffff',
    boxShadow: '0 14px 28px rgba(55, 91, 172, 0.15)'
  },
  cardA: { left: '170px', top: '36px', transform: 'rotate(14deg)' },
  cardB: { right: '114px', top: '98px', transform: 'rotate(-14deg)' },
  dot: { position: 'absolute', borderRadius: '50%', background: '#2f73ff', opacity: 0.22 },
  dotA: { left: '88px', bottom: '100px', width: '18px', height: '18px' },
  dotB: { right: '112px', bottom: '82px', width: '12px', height: '12px' },
  leftText: { position: 'relative', zIndex: 2, maxWidth: '460px' },
  leftTitle: { margin: '0 0 10px', fontSize: '28px', lineHeight: 1.25, color: '#16243d', fontWeight: 800 },
  leftDesc: { margin: 0, lineHeight: 1.85, color: '#667796', fontSize: '15px' }
}
</script>
