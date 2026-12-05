import { useUser } from "./context";
import MainRoutes from "./routes/routes";
import { LineWave } from "react-loader-spinner";

function App() {
  const { isLoading_user } = useUser();
  if (isLoading_user) {
    return (
      <section className="w-screen h-screen flex justify-center items-center">
        <LineWave
          visible={true}
          height="200"
          width="200"
          color="#800080"
          ariaLabel="line-wave-loading"
          wrapperStyle={{}}
          wrapperClass=""
          firstLineColor=""
          middleLineColor=""
          lastLineColor=""
        />
      </section>
    );
  }


  return (
    <>
      <MainRoutes />
    </>
  );
}

export default App;
