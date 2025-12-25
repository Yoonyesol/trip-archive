export const AUTH_VALIDATION = {
  NICKNAME: {
    REGEX: /^[a-zA-Z0-9ㄱ-ㅎㅏ-ㅣ가-힣]{2,20}$/,
    MESSAGE: "닉네임은 2~20자의 영문, 한글, 숫자만 가능합니다. (공백 불가)",
  },
  PASSWORD: {
    REGEX: /^(?=.*[A-Za-z])(?=.*\d)(?=.*[\W_])[A-Za-z\d\W_]{8,16}$/,
    MESSAGE: "8~16자, 영문, 숫자, 특수문자를 포함해야 합니다.",
  },
};
