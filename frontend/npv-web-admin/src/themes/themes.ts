import { createTheme } from "@mui/material/styles";
export const theme = createTheme({
 typography:{fontFamily:'"DM Sans", sans-serif',fontSize:13,button:{textTransform:"none",fontWeight:700},h1:{fontFamily:"Manrope, sans-serif"},h2:{fontFamily:"Manrope, sans-serif"},h3:{fontFamily:"Manrope, sans-serif"}},
 // Colour pairs are WCAG AA checked (PAR-3, ratios in .agent/tasks/PAR-3.md): contrastThreshold 4.5 makes
 // MUI pick label colours at AA, and action.disabled/disabledBackground replace MUI's 1.85:1 greys.
 palette:{contrastThreshold:4.5,primary:{main:"#174d3c",contrastText:"#fff"},secondary:{main:"#172923"},text:{primary:"#172923",secondary:"#5f6c64"},divider:"#e6ebe5",background:{default:"#f6f7f3",paper:"#fff"},success:{main:"#23744d"},warning:{main:"#8f560f"},error:{main:"#9e4f3b"},info:{main:"#0277bd"},action:{disabled:"#56625a",disabledBackground:"#e6ebe5"}},
 shape:{borderRadius:7},
 components:{
  MuiButton:{defaultProps:{disableElevation:true},styleOverrides:{root:{borderRadius:7,textTransform:"none",fontSize:10,fontWeight:700,padding:"10px 14px"}}},
  MuiDialog:{styleOverrides:{paper:{border:"1px solid #e6ebe5",borderRadius:13,boxShadow:"0 14px 40px #173c2810"},root:{"& .MuiBackdrop-root":{backgroundColor:"rgba(21,38,29,.5)"}}}},
  MuiDialogTitle:{styleOverrides:{root:{fontFamily:"Manrope, sans-serif",fontWeight:700,fontSize:17}}},
  MuiOutlinedInput:{styleOverrides:{root:{borderRadius:7,backgroundColor:"#fff"},notchedOutline:{borderColor:"#e6ebe5"}}},
  MuiTab:{styleOverrides:{root:{textTransform:"none",fontWeight:700,fontSize:10}}},
  MuiTableCell:{styleOverrides:{root:{borderColor:"#e6ebe5"},head:{color:"#5f6c64",fontWeight:700}}},
  MuiPaper:{styleOverrides:{root:{backgroundImage:"none"}}}
 }
});
