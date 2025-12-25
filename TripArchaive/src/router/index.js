import { createRouter, createWebHistory } from "vue-router";

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: "/",
      redirect: "/login",
    },
    {
      path: "/login",
      name: "login",
      component: () => import("../views/LoginView.vue"),
    },
    {
      path: "/trip/plan/:tripId",
      name: "tripPlan",
      component: () => import("../views/TripPlanView.vue"),
    },
    {
      path: "/signup",
      name: "signup",
      component: () => import("../views/SignupView.vue"),
    },
    {
      path: "/home/:userId",
      component: () => import("../layouts/CyLayout.vue"),
      children: [
        {
          path: "",
          name: "userHome",
          component: () => import("../views/HomeView.vue"),
        },

        {
          path: "map",
          name: "userMap",
          component: () => import("../views/MapView.vue"),
        },
        {
          path: "attractions",
          name: "userAttractions",
          component: () => import("../views/AttractionView.vue"),
        },
        {
          path: "reviews",
          name: "userReviews",
          component: () => import("../views/ReviewView.vue"),
        },
        {
          path: "profile",
          name: "userProfile",
          component: () => import("../views/MyPageView.vue"),
        },
        {
          path: "plans",
          name: "userPlans",
          component: () => import("../views/UserPlansView.vue"),
        },
      ],
    },
    {
      path: "/:pathMatch(.*)*",
      name: "not-found",
      component: () => import("../views/NotFoundView.vue"),
    },
  ],
});

export default router;
