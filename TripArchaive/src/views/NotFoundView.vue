<script setup>
import { useRouter } from "vue-router";

const router = useRouter();

const goHome = () => {
  // Try to go to user home if logged in, otherwise login/main
  // Since we don't have easy access to auth store here without importing,
  // let's just go to root which redirects to login or home.
  router.push("/");
};
</script>

<template>
  <div class="cy-background">
    <div class="cy-outer-frame">
      <div class="cy-inner-frame">
        <div class="error-container">
          <div class="error-code">404</div>
          <div class="error-title">PAGE NOT FOUND</div>
          <div class="error-message">
            요청하신 페이지를 찾을 수 없습니다.<br />
            주소가 잘못 입력되었거나, 변경 혹은 삭제되어<br />
            사용하실 수 없습니다.
          </div>
          <button class="cy-btn primary" @click="goHome">
            🏠 미니홈피로 돌아가기
          </button>
          <div class="cy-footer">TRIP ARCHIVE</div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.cy-background {
  width: 100vw;
  height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background-color: var(--cy-grey); /* Default background */
  padding: 20px;
  box-sizing: border-box;
}

.cy-outer-frame {
  width: 100%;
  max-width: 600px;
  aspect-ratio: 4 / 3;
  background-color: var(--cy-blue-light); /* Light Cyan outer */
  border-radius: 10px;
  padding: 20px;
  display: flex;
  box-shadow: 10px 10px 20px rgba(0, 0, 0, 0.1);
}

.cy-inner-frame {
  flex: 1;
  background-color: white;
  border-radius: 10px;
  border: 2px dashed var(--cy-blue-light); /* Dashed border for retro feel */
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 20px;
}

.error-container {
  text-align: center;
}

.error-code {
  font-size: 80px;
  color: var(--cy-orange, #ff9d00);
  margin-bottom: 10px;
  text-shadow: 2px 2px 0px var(--cy-text-black);
}

.error-title {
  font-size: 24px;
  font-weight: bold;
  color: var(--cy-blue, #238db4);
  margin-bottom: 20px;
}

.error-message {
  font-size: 16px;
  color: var(--cy-text-dark);
  line-height: 1.6;
  margin-bottom: 30px;
}

.cy-btn {
  padding: 10px 20px;
  border: 1px solid #1f4e79;
  background: var(--cy-blue, #238db4);
  color: white;
  cursor: pointer;
  font-size: 16px;
  border-radius: 5px;
  box-shadow: 2px 2px 0px rgba(0, 0, 0, 0.2);
  transition: all 0.1s;
}

.cy-btn:active {
  transform: translate(2px, 2px);
  box-shadow: none;
}

.cy-footer {
  margin-top: 40px;
  font-size: 12px;
  color: var(--cy-border-light);
  font-family: sans-serif;
  letter-spacing: 2px;
}
</style>
